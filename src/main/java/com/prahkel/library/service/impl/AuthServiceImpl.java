package com.prahkel.library.service.impl;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prahkel.library.dto.AuthResponse;
import com.prahkel.library.dto.LoginRequest;
import com.prahkel.library.dto.RegisterRequest;
import com.prahkel.library.exception.InvalidCredentialsException;
import com.prahkel.library.exception.MemberAlreadyExistsException;
import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.repository.LibraryMemberRepository;
import com.prahkel.library.security.JwtService;
import com.prahkel.library.service.AuthService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;



@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {
    
    // Repository for checking whether an account exists and loading/saving member credentials.
    private final LibraryMemberRepository libraryMemberRepository;

    // PasswordEncoder provides BCrypt hashing and password verification.
    private final PasswordEncoder passwordEncoder;

    // JWT service creates a signed token after a successful login.
    private final JwtService jwtService;

    /**
     * Creates the authentication service with its repository, password encoder, and JWT provider.
     *
     * Registration is handled here rather than by POST /members. The member-creation endpoint
     * creates a LibraryMember without password data and may later be used for admin/org paths.
     * Authentication owns passwords, so password fields belong in auth requests such as
     * RegisterRequest and LoginRequest, not CreateMemberRequest.
     */
    public AuthServiceImpl(LibraryMemberRepository libraryMemberRepository,
                            PasswordEncoder passwordEncoder, JwtService jwtService){
        this.libraryMemberRepository = libraryMemberRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Registers a new library member and stores a hashed password.
     *
     * This method does not reuse or add a password field to CreateMemberRequest.
     * The separate RegisterRequest supplies the password that belongs to AuthService.
     */
    @Override
    @Transactional
    public LibraryMember register(@Valid @NotNull RegisterRequest request){
        // Reject an existing email before creating the member.
        if ( libraryMemberRepository.existsByEmailIgnoreCase(request.email())) {
            throw new MemberAlreadyExistsException(
                "Member with Email: " + request.email() + " already exists.");
        }

        // Create the member details. Registration is where authentication credentials are attached.
        LibraryMember member = new LibraryMember(
            request.name(), request.email(), request.type()
        );

        // BCrypt generates a salted hash for the submitted password.
        // The same password produces a different hash each time because encode() creates a new salt.
        // The original password is never stored or converted into reversible text.
        member.setPasswordHash(passwordEncoder.encode(request.password()));

        try{
            return libraryMemberRepository.saveAndFlush(member);
        } catch(DataIntegrityViolationException exception){
            // A second registration could race past the existence check and hit the database constraint.
            // Convert that database exception into the same user-facing duplicate-member result.
            // Same race fallback as LibraryMemberServiceImpl.createMember.
            throw new MemberAlreadyExistsException(
                "A member with Email: " + request.email() + " already exists."
            );
        }
    }

    /**
     * Authenticates a member and returns a JWT-backed login response.
     *
     * Unknown email addresses and incorrect passwords intentionally produce the same message.
     * This prevents callers from using login errors to determine whether an account exists.
     */
    @Override
    public AuthResponse login(@Valid @NotNull LoginRequest request){
        // Look up the account by email case-insensitively.
        // Return the generic credential error for an unknown email instead of revealing that it is absent.
        LibraryMember member = libraryMemberRepository.findByEmailIgnoreCase(request.email())
            .orElseThrow(() -> new InvalidCredentialsException(
                "Invalid email or password.")
        );

        // Some members may be created through POST /members and therefore have no password yet.
        // In that case, or when matches() fails, reject login with the same generic message.
        //
        // BCrypt matches() does not decrypt passwordHash. It combines the submitted password
        // with the salt stored inside the encoded hash, re-hashes it, and securely compares results.
        if (member.getPasswordHash() == null 
            || !passwordEncoder.matches(request.password(),
            member.getPasswordHash())){
                throw new InvalidCredentialsException("Invalid email or password.");
        }
        
        // A matching password confirms the account. Generate a signed JWT and return the login data.
        return new AuthResponse(
            jwtService.generateToken(member),
            member.getId(),
            member.getEmail(),
            member.getType()
        );
        
    }
}
