package com.huake.erp.system;

import com.huake.erp.user.service.SysRoleService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;

/**
 * TODO
 *
 * @author Liuzy
 * @since 2023-10-30
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@RunWith(SpringRunner.class)
@ActiveProfiles(value = "local")
public class RoleTest {

    @Resource
    SysRoleService roleService;

    @Test
    public void GetRoleTree() {

    }
}
