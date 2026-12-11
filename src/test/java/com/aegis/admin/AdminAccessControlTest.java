package com.aegis.admin;

import com.aegis.admin.service.AdminService;
import com.aegis.admin.web.AdminController;
import com.aegis.auth.model.User;
import com.aegis.auth.service.SessionManager;
import com.aegis.auth.web.AdminInterceptor;
import com.aegis.auth.web.AuthInterceptor;
import com.aegis.batch.ReconciliationService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import javax.servlet.http.Cookie;
import java.util.Collections;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Regression test for CWE-306 on {@code /admin/**}: every admin endpoint must
 * require an authenticated session with the ADMIN role.
 */
@RunWith(SpringRunner.class)
@WebMvcTest(AdminController.class)
@Import({AuthInterceptor.class, AdminInterceptor.class, SessionManager.class})
public class AdminAccessControlTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SessionManager sessionManager;

    @MockBean
    private AdminService adminService;

    @MockBean
    private ReconciliationService reconciliationService;

    @Test
    public void anonymousUserIsRedirectedToLoginForEveryAdminEndpoint() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/users")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/admin/reconciliation/run")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));

        verifyNoInteractions(adminService, reconciliationService);
    }

    @Test
    public void nonAdminUsersAreForbidden() throws Exception {
        for (String role : new String[] {"MEMBER", "ADJUSTER"}) {
            Cookie cookie = sessionCookie(role);
            mvc.perform(get("/admin").cookie(cookie)).andExpect(status().isForbidden());
            mvc.perform(get("/admin/users").cookie(cookie)).andExpect(status().isForbidden());
            mvc.perform(post("/admin/reconciliation/run").cookie(cookie)).andExpect(status().isForbidden());
        }

        verifyNoInteractions(adminService, reconciliationService);
    }

    @Test
    public void adminUserCanUseAdminEndpoints() throws Exception {
        when(adminService.listAllUsers()).thenReturn(Collections.emptyList());
        when(reconciliationService.run()).thenReturn(new ReconciliationService.ReconciliationResult("OK", 0, 0));
        Cookie cookie = sessionCookie("ADMIN");

        mvc.perform(get("/admin/users").cookie(cookie)).andExpect(status().isOk());
        mvc.perform(post("/admin/reconciliation/run").cookie(cookie)).andExpect(status().isOk());

        verify(adminService).listAllUsers();
        verify(reconciliationService).run();
    }

    private Cookie sessionCookie(String role) {
        User user = new User();
        user.setId(42L);
        user.setUsername("test-" + role.toLowerCase());
        user.setRole(role);
        return new Cookie(SessionManager.COOKIE_NAME, sessionManager.create(user).getSessionId());
    }
}
