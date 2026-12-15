package com.huake.erp.system;

import com.google.common.collect.Lists;
import org.junit.Test;

import java.util.List;

/**
 * 新增菜单历史数据处理
 *
 * @author heyangyang
 * @since 2024-03-29
 */
public class RoleMenuTest {

    List<Long> menuIds = Lists.newArrayList(
            1773242364740513792L,
            1773242449486426112L,
            1773242548199370752L,
            1773242626943234048L,
            1773267013134200832L,
            1773266944225980416L,
            1773266881705684992L,
            1773266525437308928L,
            1773259380100706304L,
            1773259163544596480L,
            1773258955943325696L,
            1773258780831133696L,
            1773243366478721024L,
            1773243285029531648L,
            1773243202582097920L,
            1773242298134966272L,
            1773241338251718656L,
            1773240893554831360L
    );

    @Test
    public void test() {

        String sql = new StringBuilder("INSERT INTO sys_role_menu ")
                .append("SELECT role.role_id, %s, role.tenant_id ")
                .append("FROM sys_role role  ")
                .append("WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu srm WHERE role.role_id = srm.role_id  ")
                .append("AND role.tenant_id = srm.tenant_id ")
                .append("AND srm.menu_id = %s ")
                .append(") AND delete_flag = 0;").toString();

        for (Long menuId : menuIds) {
            System.out.println(String.format(sql, menuId, menuId));
        }

    }

}
