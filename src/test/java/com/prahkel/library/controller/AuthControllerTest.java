package com.prahkel.library.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.prahkel.library.dto.AuthResponse;
import com.prahkel.library.dto.LoginRequest;
import com.prahkel.library.dto.RegisterRequest;
import com.prahkel.library.exception.InvalidCredentialsException;
import com.prahkel.library.exception.MemberAlreadyExistsException;
import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.model.MemberType;
import com.prahkel.library.security.JwtAccessDeniedHandler;
import com.prahkel.library.security.JwtAuthenticationEntryPoint;
import com.prahkel.library.security.JwtService;
import com.prahkel.library.security.SecurityConfig;
import com.prahkel.library.service.AuthService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
public class AuthControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;



    @Test
    void register_shouldReturn201WithMemberEmail() throws Exception {
        RegisterRequest request = new RegisterRequest(
            "Giver",
            "giver@test.com",
            "password123",
            MemberType.INDIVIDUAL
        );
        LibraryMember member = new LibraryMember(
            "Giver",
            "giver@test.com",
            MemberType.INDIVIDUAL
        );
        member.setId(1L);

        when(authService.register(any(RegisterRequest.class))).thenReturn(member);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("giver@test.com"));
    }

    @Test
    void register_shouldReturn409WhenEmailAlreadyExists() throws Exception {
        RegisterRequest request = new RegisterRequest(
            "Giver",
            "giver@test.com",
            "password123",
            MemberType.INDIVIDUAL
        );

        when(authService.register(any(RegisterRequest.class))).thenThrow(
            new MemberAlreadyExistsException(
                "Member with Email: giver@test.com already exists."
            )
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void register_shouldReturn400ForShortPassword() throws Exception {
        RegisterRequest request = new RegisterRequest(
            "Giver",
            "giver@test.com",
            "short",
            MemberType.INDIVIDUAL
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(authService, never()).register(any());
    }

    @Test
    void login_shouldReturn200WithToken() throws Exception{
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new AuthResponse("token-123",
                1L, "giver@test.com", MemberType.INDIVIDUAL)
        );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"giver@test.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-123"))
                .andExpect(jsonPath("$.memberId").value(1));
    }

    @Test
    void login_shouldReturn401WhenCredentialsAreInvalid() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenThrow(
            new InvalidCredentialsException("Invalid email or password.")
        );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"giver@test.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

}
