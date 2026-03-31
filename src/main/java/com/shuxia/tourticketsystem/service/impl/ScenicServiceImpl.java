package com.shuxia.tourticketsystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shuxia.tourticketsystem.entity.Scenic;
import com.shuxia.tourticketsystem.mapper.ScenicMapper;
import com.shuxia.tourticketsystem.service.ScenicService;
import com.shuxia.tourticketsystem.vo.ScenicVO;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ScenicServiceImpl implements ScenicService {

    private final ScenicMapper scenicMapper;

    public ScenicServiceImpl(ScenicMapper scenicMapper) {
        this.scenicMapper = scenicMapper;
    }

    @Override
    public List<ScenicVO> listAvailable() {
        List<Scenic> scenicList = scenicMapper.selectList(new LambdaQueryWrapper<Scenic>()
                .eq(Scenic::getStatus, 1)
                .orderByAsc(Scenic::getId));
        return scenicList.stream().map(this::toVO).collect(Collectors.toList());
    }

    private ScenicVO toVO(Scenic scenic) {
        ScenicVO vo = new ScenicVO();
        vo.setId(scenic.getId());
        vo.setScenicName(scenic.getScenicName());
        vo.setAddress(scenic.getAddress());
        vo.setOpenTime(scenic.getOpenTime());
        vo.setCloseTime(scenic.getCloseTime());
        return vo;
    }
}

