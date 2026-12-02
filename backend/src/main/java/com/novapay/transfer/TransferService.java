package com.novapay.transfer;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.novapay.account.Account;
import com.novapay.account.AccountRepository;
import com.novapay.account.AccountStatus;
import com.novapay.ledger.Direction;
import com.novapay.ledger.LedgerService;
import com.novapay.ledger.Transaction;
import com.novapay.ledger.TransactionType;
import com.novapay.user.User;
import com.novapay.user.UserRepository;
import com.novapay.user.UserStatus;

import jakarta.transaction.Transactional;

@Service 
public class TransferService {
    private final AccountRepository accountRepo ; 
    private final UserRepository userRepo;
    private final LedgerService ledgerService ; 

    public TransferService(AccountRepository accountRepo , UserRepository userRepo , LedgerService ledgerService){
        this.accountRepo =accountRepo ; 
        this.userRepo = userRepo ; 
        this.ledgerService = ledgerService ; 

    }

    @Transactional 
    public Transaction transferInternal(UUID userId , UUID fromAccountId ,UUID toAccountId , BigDecimal amount , String description ){
        if(fromAccountId.equals(toAccountId)){
            throw new IllegalStateException("SAME_ACCOUNT");
        }

        if(amount == null || amount.signum() <= 0 ){
            throw new IllegalStateException("INVALID_AMOUNT");
        }

        Account from = loadActive(userId, fromAccountId);
        Account to = loadActive(userId, toAccountId); 

        ensureSufficientFunds(from, amount);

        var entries = List.of(
            new LedgerService.EntrySpec(fromAccountId, Direction.C, amount),
            new LedgerService.EntrySpec(toAccountId,   Direction.D, amount)
        );

        return ledgerService.postTransaction(userId,TransactionType.TRANSFER_INTERNAL, description, entries);

    }

    @Transactional 
    public Transaction transferExternal(UUID fromUserId , UUID fromAccountId , UUID toUserId ,UUID toAccountId  ,BigDecimal amount , String description ){
        if (fromUserId.equals(toUserId)) {
            throw new IllegalStateException("SAME_USER_USE_INTERNAL");
        }

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalStateException("INVALID_AMOUNT");
        }

        Account from = loadActive(fromUserId, fromAccountId);
        Account to = loadActive(toUserId, toAccountId);

        User toUser = userRepo.findById(toUserId).orElseThrow(() -> new IllegalStateException("USER_NOT_FOUND"));

        if (toUser.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalStateException("RECIPIENT_INVALID");
        }

        ensureSufficientFunds(from, amount);

        var entries = List.of(
            new LedgerService.EntrySpec(fromAccountId, Direction.C, amount),
            new LedgerService.EntrySpec(toAccountId,   Direction.D, amount)
        );

        return ledgerService.postTransaction(fromUserId, TransactionType.TRANSFER_EXTERNAL, description, entries);
    }
    
    private Account loadActive(UUID userId , UUID accountId){
        Account a = accountRepo.findByIdAndUserId(accountId, userId)
            .orElseThrow(() -> new IllegalStateException("ACCOUNT_NOT_FOUND"));
        if (a.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("ACCOUNT_CLOSED");
        }
        return a;
    }

    private void ensureSufficientFunds(Account from , BigDecimal amount){
        if (from.getType().isAsset()) {
            BigDecimal bal = ledgerService.balanceOf(from.getId());
            if (bal.compareTo(amount) < 0 ) {
                throw new IllegalStateException("INSUFFICIENT_FUNDS");
            }
        }
    }
}
