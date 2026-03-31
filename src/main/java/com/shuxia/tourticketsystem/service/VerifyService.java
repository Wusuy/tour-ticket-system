package com.shuxia.tourticketsystem.service;

import com.shuxia.tourticketsystem.dto.VerifyCheckRequest;
import com.shuxia.tourticketsystem.vo.VerifyResultVO;

public interface VerifyService {

    VerifyResultVO check(Long verifierId, VerifyCheckRequest request);
}

