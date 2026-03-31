package com.shuxia.tourticketsystem.service;

import com.shuxia.tourticketsystem.dto.LoginRequest;
import com.shuxia.tourticketsystem.vo.LoginVO;

public interface AuthService {

    LoginVO login(LoginRequest request);
}

