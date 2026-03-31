package com.shuxia.tourticketsystem.service;

import com.shuxia.tourticketsystem.vo.TicketVO;
import java.util.List;

public interface TicketService {

    List<TicketVO> listByScenicId(Long scenicId);

    TicketVO getTicketDetail(Long ticketId);
}

