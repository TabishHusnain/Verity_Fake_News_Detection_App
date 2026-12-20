package com.verity.app.domain.ai;

import android.content.Context;
import com.verity.app.domain.model.VerificationRequest;
import com.verity.app.domain.model.VerificationResult;

public interface VerificationEngine {
    String getEngineName();
    boolean isAvailable(Context context);
    VerificationResult verify(Context context, VerificationRequest request, EvidenceBundle evidence) throws Exception;
}
