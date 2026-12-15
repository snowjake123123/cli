package com.huake.erp.system;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.user.entity.SysUser;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;

public class CollectionToMapTest {

    public static void main(String[] args) {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setRealName("张三");
        SysUser user2 = new SysUser();
        user2.setUserId(1L);
        user2.setRealName("李四");

        List<SysUser> userLists = Lists.newArrayList(user, user2);

        System.out.println(CollUtil.toMap(userLists, new HashMap<>(), SysUser::getUserId, SysUser::getRealName));

    }

    @Test
    public void testToList() {
        BizDomesticOrderBase orderBase = new BizDomesticOrderBase();
        orderBase.setOrderCode("111");
        List<BizDomesticOrderBase> orderBases = Lists.newArrayList(orderBase);
        List<String> databaseCodes = orderBases.stream().map(BizDomesticOrderBase::getOrderCode).toList();
        databaseCodes.add("importingCodes");
    }
}
