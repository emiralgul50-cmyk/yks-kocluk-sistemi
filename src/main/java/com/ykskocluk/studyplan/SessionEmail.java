package com.ykskocluk.studyplan;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

public interface SessionEmail {
    String current();
}

@Component
class SecurityEmail implements SessionEmail {
    public String current() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || !auth.getName().contains("@")) throw StudentAccess.denied();
        return auth.getName();
    }
}
