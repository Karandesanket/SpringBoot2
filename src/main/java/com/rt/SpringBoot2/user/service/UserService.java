package com.rt.SpringBoot2.user.service;

import com.rt.SpringBoot2.user.dto.LoginRequest;
import com.rt.SpringBoot2.user.dto.LoginResponse;
import com.rt.SpringBoot2.user.dto.RegisterUserRequest;
import com.rt.SpringBoot2.user.dto.RegisteredUserResponse;

public interface UserService {

    RegisteredUserResponse register(RegisterUserRequest request);

    LoginResponse login(LoginRequest request);
}