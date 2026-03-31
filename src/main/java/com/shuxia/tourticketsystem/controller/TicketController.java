package com.shuxia.tourticketsystem.controller;

import com.shuxia.tourticketsystem.common.result.Result;
import com.shuxia.tourticketsystem.service.TicketService;
import com.shuxia.tourticketsystem.vo.TicketVO;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ticket")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/list")
    public Result<List<TicketVO>> list(@RequestParam Long scenicId) {
        return Result.success(ticketService.listByScenicId(scenicId));
    }

    @GetMapping("/{id}")
    public Result<TicketVO> detail(@PathVariable Long id) {
        return Result.success(ticketService.getTicketDetail(id));
    }
}

