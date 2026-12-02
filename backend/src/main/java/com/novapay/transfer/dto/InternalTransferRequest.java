package com.novapay.transfer.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InternalTransferRequest(
    @NotNull UUID fromAccountId , 
    @NotNull UUID toAccountId , 
    @NotNull @DecimalMin("0.0001") BigDecimal amount , 
    @Size(max = 500) String description
){}
