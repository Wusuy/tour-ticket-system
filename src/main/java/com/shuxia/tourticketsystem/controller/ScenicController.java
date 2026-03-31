package com.shuxia.tourticketsystem.controller;

import com.shuxia.tourticketsystem.common.result.Result;
import com.shuxia.tourticketsystem.service.ScenicService;
import com.shuxia.tourticketsystem.vo.ScenicVO;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/scenic")
public class ScenicController {

    private final ScenicService scenicService;

    public ScenicController(ScenicService scenicService) {
        this.scenicService = scenicService;
    }

    @GetMapping("/list")
    public Result<List<ScenicVO>> list() {
        return Result.success(scenicService.listAvailable());
    }
}

