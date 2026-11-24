package com.lechon.ordering.response;

import java.util.List;

/** {@code current} is the latest submission; {@code history} lists all submissions, newest first. ID numbers are masked. */
public record MyVerificationResponse(VerificationResponse current, List<VerificationResponse> history) {}
