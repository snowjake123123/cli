package com.huake.erp.system.menu;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.annotation.EditRecord;
import com.huake.erp.user.service.SysMenuService;
import com.huake.erp.user.vo.req.SysMenuUpsertVo;
import com.huake.erp.user.vo.resp.SysUserVo;
import lombok.SneakyThrows;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@RunWith(SpringRunner.class)
@ActiveProfiles(value = "local")
public class MenuControllerTest {

    @Resource
    private WebApplicationContext context;
    private MockMvc mockMvc;
    @Resource
    SysMenuService menuService;

    @Resource
    PasswordEncoder passwordEncoder;


    @Before
    public void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
//        loginTest();

    }

    @SneakyThrows
    @Test
    public void loginTest() {
        String encode = passwordEncoder.encode("123456");
        System.out.println(encode);
        String url = "/login";
        MockHttpServletRequestBuilder httpRequest =
                MockMvcRequestBuilders.post(url)
                        .header("Authorization", "Bearer eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzUxMiJ9.eyJ1c2VyU3RhdHVzIjowLCJ1c2VyQXZhdGFyIjoiIiwiaXNzIjoiaHR0cHM6Ly93d3cucWlsdXNvZnQuY29tIiwiZW5hYmxlZCI6dHJ1ZSwiY2FwYWNpdHkiOjAsImRlbGV0ZUZsYWciOjAsInBhc3N3b3JkIjoiUXpHTlVtNW9KZDRraElCTTV4UE9zdUJZdG1WNm1mUmJ3Q0IzZjBPc2dKWUJqbWd3NGJlcktXMzJ4N3kxUVRGUHoydzdYbkFwekdQL1NqV0FDYlFqUEtXL25hVG9qaTU0RTg2aUIrUUJZbW5rUjBlWGQxTVJIVEpHQURHR3lNeXl3d2M0M1ZsMVNkQjROY1VjblNYbFI1NWtkVWxKTzhVSThZalhoa1dQVTdRPSIsInRlbmFudE5hbWUiOiLmqZnpub_mjqfogqEiLCJ1cGRhdGVCeSI6MCwidXNlckVtYWlsIjoiIiwiZXhwIjoxNjcyMTM3MjA1LCJpYXQiOjE2NzIxMjY0MDUsImp0aSI6ImY0MjY5MWFhLTBiODEtNDg5Zi04MTY2LTRkODNmZWUzNzA4ZCIsImFjY291bnROb25Mb2NrZWQiOnRydWUsIm1lbnVMaXN0IjpbeyJwYXJlbnRJZCI6MCwiZGVsZXRlRmxhZyI6MCwiY3JlYXRlQnkiOjAsInVwZGF0ZUJ5IjowfSx7InBhcmVudElkIjowLCJkZWxldGVGbGFnIjowLCJjcmVhdGVCeSI6MCwidXBkYXRlQnkiOjB9XSwiY3JlZGVudGlhbHNOb25FeHBpcmVkIjp0cnVlLCJzZXgiOjAsInJvbGVMaXN0IjpbeyJyb2xlSWQiOjEsInJvbGVOYW1lIjoi6LaF57qn566h55CG5ZGYIiwicGFyZW50SWQiOjAsInJvbGVDb2RlIjoiUk9MRV9ST09UIiwiZGVsZXRlRmxhZyI6MCwiY3JlYXRlQnkiOjAsInVwZGF0ZUJ5IjowfSx7InJvbGVJZCI6Miwicm9sZU5hbWUiOiLlrZDnrqHnkIblkZgiLCJwYXJlbnRJZCI6MCwicm9sZUNvZGUiOiJST0xFX3N1Yl9hZG1pbiIsImRlbGV0ZUZsYWciOjAsImNyZWF0ZUJ5IjowLCJ1cGRhdGVCeSI6MH1dLCJ1c2VySWQiOjEsImF1dGhvcml0aWVzIjpbeyJhdXRob3JpdHkiOiJST0xFX1JPT1QifSx7ImF1dGhvcml0eSI6IlJPTEVfc3ViX2FkbWluIn1dLCJyZWFsTmFtZSI6ImFkbWluIiwiY3JlYXRlQnkiOjAsInBob25lTnVtYmVyIjoiIiwibmJmIjoxNjcyMTI2NDA1LCJ0ZW5hbnRJZCI6MSwiYWNjb3VudE5vbkV4cGlyZWQiOnRydWUsInVzZXJuYW1lIjoiYWRtaW4ifQ.M8LySHa8jwYeOabl8NqJ6egO2_2QgJuGTaNa2jY0_Tn_UqpAsrvfWMNChMlJtJ5N2gsPCAIxX8DOtFuzu3deCQ")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        MvcResult result = mockMvc.perform(httpRequest)
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();
        String content = result.getResponse().getContentAsString();
        int code = result.getResponse().getStatus();
        Assert.assertEquals(code, 200);
        System.out.println(content);
    }

    @Test
    public void get() throws Exception {
        long menuId = 1607658509262135297L;

        String url = "/admin/menu/" + menuId;
        MockHttpServletRequestBuilder httpRequest =
                MockMvcRequestBuilders.get(url)
                        .contentType(MediaType.APPLICATION_JSON);
        MvcResult result = mockMvc.perform(httpRequest)
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();
        String content = result.getResponse().getContentAsString();
        int code = result.getResponse().getStatus();
        Assert.assertEquals(code, 200);
        System.out.println(content);

    }

    @SneakyThrows
    @Test
    public void list() {
        String url = "/admin/menu/list";

        MockHttpServletRequestBuilder httpRequest =
                MockMvcRequestBuilders.get(url)
                        .contentType(MediaType.APPLICATION_JSON);
        MvcResult result = mockMvc.perform(httpRequest)
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();
        String content = result.getResponse().getContentAsString();
        int code = result.getResponse().getStatus();
        Assert.assertEquals(code, 200);
        System.out.println(content);
    }

    @Test
    public void tree() throws Exception {
        String url = "/admin/menu/tree";
        MockHttpServletRequestBuilder httpRequest =
                MockMvcRequestBuilders.get(url)
                        .contentType(MediaType.APPLICATION_JSON);
        MvcResult result = mockMvc.perform(httpRequest)
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();
        String content = result.getResponse().getContentAsString();
        int code = result.getResponse().getStatus();
        Assert.assertEquals(code, 200);
        System.out.println(content);
    }

    @Test
    public void insert() throws Exception {
        String requestUrl = "/admin/menu/insert";
        List<SysMenuUpsertVo> menuList = generateInsertParam();
        for (var menu : menuList) {
            ObjectMapper objectMapper = new ObjectMapper();
            MockHttpServletRequestBuilder httpRequest =
                    MockMvcRequestBuilders.post(requestUrl)
                            .content(objectMapper.writeValueAsString(menu))
                            .header("Authorization", "Bearer eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzUxMiJ9.eyJ1c2VyU3RhdHVzIjowLCJ1c2VyQXZhdGFyIjoiIiwiaXNzIjoiaHR0cHM6Ly93d3cucWlsdXNvZnQuY29tIiwiZW5hYmxlZCI6dHJ1ZSwiY2FwYWNpdHkiOjAsImRlbGV0ZUZsYWciOjAsInBhc3N3b3JkIjoiUXpHTlVtNW9KZDRraElCTTV4UE9zdUJZdG1WNm1mUmJ3Q0IzZjBPc2dKWUJqbWd3NGJlcktXMzJ4N3kxUVRGUHoydzdYbkFwekdQL1NqV0FDYlFqUEtXL25hVG9qaTU0RTg2aUIrUUJZbW5rUjBlWGQxTVJIVEpHQURHR3lNeXl3d2M0M1ZsMVNkQjROY1VjblNYbFI1NWtkVWxKTzhVSThZalhoa1dQVTdRPSIsInRlbmFudE5hbWUiOiLmqZnpub_mjqfogqEiLCJ1cGRhdGVCeSI6MCwidXNlckVtYWlsIjoiIiwiZXhwIjoxNjcyMTM3MjA1LCJpYXQiOjE2NzIxMjY0MDUsImp0aSI6ImY0MjY5MWFhLTBiODEtNDg5Zi04MTY2LTRkODNmZWUzNzA4ZCIsImFjY291bnROb25Mb2NrZWQiOnRydWUsIm1lbnVMaXN0IjpbeyJwYXJlbnRJZCI6MCwiZGVsZXRlRmxhZyI6MCwiY3JlYXRlQnkiOjAsInVwZGF0ZUJ5IjowfSx7InBhcmVudElkIjowLCJkZWxldGVGbGFnIjowLCJjcmVhdGVCeSI6MCwidXBkYXRlQnkiOjB9XSwiY3JlZGVudGlhbHNOb25FeHBpcmVkIjp0cnVlLCJzZXgiOjAsInJvbGVMaXN0IjpbeyJyb2xlSWQiOjEsInJvbGVOYW1lIjoi6LaF57qn566h55CG5ZGYIiwicGFyZW50SWQiOjAsInJvbGVDb2RlIjoiUk9MRV9ST09UIiwiZGVsZXRlRmxhZyI6MCwiY3JlYXRlQnkiOjAsInVwZGF0ZUJ5IjowfSx7InJvbGVJZCI6Miwicm9sZU5hbWUiOiLlrZDnrqHnkIblkZgiLCJwYXJlbnRJZCI6MCwicm9sZUNvZGUiOiJST0xFX3N1Yl9hZG1pbiIsImRlbGV0ZUZsYWciOjAsImNyZWF0ZUJ5IjowLCJ1cGRhdGVCeSI6MH1dLCJ1c2VySWQiOjEsImF1dGhvcml0aWVzIjpbeyJhdXRob3JpdHkiOiJST0xFX1JPT1QifSx7ImF1dGhvcml0eSI6IlJPTEVfc3ViX2FkbWluIn1dLCJyZWFsTmFtZSI6ImFkbWluIiwiY3JlYXRlQnkiOjAsInBob25lTnVtYmVyIjoiIiwibmJmIjoxNjcyMTI2NDA1LCJ0ZW5hbnRJZCI6MSwiYWNjb3VudE5vbkV4cGlyZWQiOnRydWUsInVzZXJuYW1lIjoiYWRtaW4ifQ.M8LySHa8jwYeOabl8NqJ6egO2_2QgJuGTaNa2jY0_Tn_UqpAsrvfWMNChMlJtJ5N2gsPCAIxX8DOtFuzu3deCQ")
                            .contentType(MediaType.APPLICATION_JSON);
            MvcResult result = mockMvc.perform(httpRequest)
                    .andExpect(MockMvcResultMatchers.status().isOk())
                    .andReturn();
            int statusCode = result.getResponse().getStatus();
            String content = result.getResponse().getContentAsString();
            System.out.println("statusCode: " + statusCode);
            System.out.println("返回结果 content: " + content);
            Assert.assertEquals(statusCode, 200);
        }
    }

    @SneakyThrows
    private List<SysMenuUpsertVo> generateInsertParam() {
        var menuList = menuService.list();
        List<SysMenuUpsertVo> list = new ArrayList<>();
        for (int m = 0; m < menuList.size(); m++) {
            for (int i = 0; i < 10; i++) {
                SysMenuUpsertVo menu = new SysMenuUpsertVo();
                menu.setPermission("sys:menu:list");
                menu.setIsFrame(0);
                menu.setOrderNum(1);
                menu.setBtnFlag("btn_add");
                menu.setParentIds("0");
                menu.setDeleteFlag(0);
                menu.setMenuName("test" + (i) + 10);
                menu.setRequestPath("/admin/test/abc");
                menu.setParentId(menuList.get(m).getMenuId());
                menu.setRemarks("这只是个测试");
                menu.setMenuType(1);
                list.add(menu);
            }
        }
        return list;

    }


    @Test
    public void update() {
        //更新或查询时候先把已经打标记的老数据存入库中
        SysUserVo vo = new SysUserVo();
        vo.setTenantId(123123123L);
        vo.setCreateBy(12312L);
        vo.setCreateName("abc");
        vo.setNetType(15);
        vo.setRealName("ajhjkk");
        vo.setUserNo("agbc");
        vo.setUserEmail("addd@ccccd");
        //转换bean到Map
        Map<String, Object> map = BeanUtil.beanToMap(vo);
        //取出打标记的字段
        String[] flagFields = Arrays.stream(ReflectUtil.getFields(SysUserVo.class,
                        field -> field.isAnnotationPresent(EditRecord.class)))
                .map(Field::getName).toArray(String[]::new);
        //取出打标记的字段的Map
        Map<String, Object> filterMap = MapUtil.filter(map, flagFields);
        //写入缓存
        RedisUtil.hashSet(key, filterMap);
    }

    @Test
    public void delete() {
    }

    String key = "1:SYS:USER:EDIT:1625421652419710977";

    @Test
    public void eidt() {

    }

    //批量修改时候使用
    @Test
    public void batchUpdate() {
        //缓存中存储的旧值
//        Map<String, Object> oldVo = RedisUtil.hashGet(key);
        //前端传输过来的新VO
        SysUserVo newVo = getNewObj();
        //新VO转为Map 空或NULL不转换
        Map<String, Object> newVoMap = BeanUtil.beanToMap(newVo, false, true);
        //取出新VO的Key
        List<String> keys = new ArrayList<>(newVoMap.keySet());
        for (String newKey : keys) {
            Object oldValue = RedisUtil.hashGet(key, newKey);
            Object newVale = newVoMap.get(newKey);
            if (!ObjectUtil.equal(oldValue, newVale)) {
                // 如果newValue和oldValue 不想当说明已经变更过了；
                System.out.println("todo 如果newValue和oldValue 不想当说明已经变更过了");
            }
        }


//
//
//        //vo中标记要修改的字段全部取出来
//        String[] array = Arrays.stream(ReflectUtil.getFields(SysUserVo.class, field -> field.isAnnotationPresent(EditRecord.class)))
//                .map(Field:getName).toArray(String[]:new);
//        Map<String, Object> resultMap = MapUtil.filter(newVoMap, array);
//
//
//        RedisUtil.hashMultiGet(key, keys);
//
//
//        System.out.println(array);
    }

    private SysUserVo getNewObj() {
        SysUserVo vo = new SysUserVo();
        vo.setUserNo("5678910");
        return vo;
    }
}
