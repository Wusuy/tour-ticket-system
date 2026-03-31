package com.shuxia.tourticketsystem.controller;

import com.shuxia.tourticketsystem.common.result.Result;
import com.shuxia.tourticketsystem.dto.VerifyCheckRequest;
import com.shuxia.tourticketsystem.service.VerifyService;
import com.shuxia.tourticketsystem.utils.UserContext;
import com.shuxia.tourticketsystem.vo.VerifyResultVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/verify")
public class VerifyController {

    private final VerifyService verifyService;

    public VerifyController(VerifyService verifyService) {
        this.verifyService = verifyService;
    }

    @PostMapping("/check")
    public Result<VerifyResultVO> check(@Valid @RequestBody VerifyCheckRequest request) {
        return Result.success(verifyService.check(UserContext.getUserId(), request));
    }
}

