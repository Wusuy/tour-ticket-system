package com.shuxia.tourticketsystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shuxia.tourticketsystem.dto.LoginRequest;
import com.shuxia.tourticketsystem.entity.User;
import com.shuxia.tourticketsystem.exception.BizException;
import com.shuxia.tourticketsystem.mapper.UserMapper;
import com.shuxia.tourticketsystem.service.AuthService;
import com.shuxia.tourticketsystem.utils.JwtUtil;
import com.shuxia.tourticketsystem.vo.LoginVO;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    public AuthServiceImpl(UserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public LoginVO login(LoginRequest request) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername())
                .last("limit 1"));
        if (user == null || !user.getPassword().equals(request.getPassword())) {
            throw new BizException(401, "Username or password is incorrect");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "User is disabled");
        }
        LoginVO loginVO = new LoginVO();
        loginVO.setToken(jwtUtil.generateToken(user.getId()));
        loginVO.setUserId(user.getId());
        loginVO.setUsername(user.getUsername());
        loginVO.setRealName(user.getRealName());
        return loginVO;
    }
}

