package com.novapay.transfer;

import com.novapay.ledger.LedgerEntryRepository;
import com.novapay.ledger.Transaction;
import com.novapay.ledger.dto.TransactionResponse;
import com.novapay.transfer.dto.ExternalTransferRequest;
import com.novapay.transfer.dto.InternalTransferRequest;
import com.novapay.user.User;
import com.novapay.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;




@RestController 
@RequestMapping("/api/transfers")
public class TransferController {
    private TransferService transferService ; 
    private UserRepository userRepo ;
    private LedgerEntryRepository entryRepo ; 
    
    public TransferController(TransferService transferService , UserRepository userRepo , LedgerEntryRepository entryRepo ){
        this.transferService = transferService;
        this.userRepo = userRepo ; 
        this.entryRepo = entryRepo ; 
    }

    @PostMapping("/internal")
    public ResponseEntity<TransactionResponse> internal(Authentication auth ,@Valid @RequestBody InternalTransferRequest req) {
        UUID userId = (UUID) auth.getPrincipal();
        Transaction tx  = transferService.transferInternal(userId, req.fromAccountId(),req.toAccountId(),req.amount(),req.description());

        
        return ResponseEntity.status(201).body(TransactionResponse.of(tx, entryRepo.findByTransactionId(tx.getId())));
    }

    @PostMapping("/external")
    public ResponseEntity<TransactionResponse> external(Authentication auth , @Valid @RequestBody ExternalTransferRequest req){
        UUID userId =(UUID) auth.getPrincipal();

        User toUser = userRepo.findByEmailIgnoreCase(req.toEmail().trim().toLowerCase()).orElseThrow(() -> new IllegalStateException("RECIPIENT_NOT_FOUND"));

        Transaction tx = transferService.transferExternal(userId, req.fromAccountId(), toUser.getId(),req.toAccountId(),req.amount(), req.description());

        return ResponseEntity.status(201).body(TransactionResponse.of(tx,entryRepo.findByTransactionId(tx.getId()))) ; 
    }
    
    

}
