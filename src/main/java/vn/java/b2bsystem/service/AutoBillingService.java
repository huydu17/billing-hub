package vn.java.b2bsystem.service;

import vn.java.b2bsystem.dto.response.AutoBillingBatchResult;
import vn.java.b2bsystem.entity.User;

import java.time.LocalDate;

public interface AutoBillingService {
    AutoBillingBatchResult executeAutoBilling(LocalDate asOfDate, boolean autoIssue, User triggeredBy);
}
