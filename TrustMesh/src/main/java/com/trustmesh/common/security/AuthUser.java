package com.trustmesh.common.security;

import com.trustmesh.common.enums.Role;

public record AuthUser(Long id, Role role) {}