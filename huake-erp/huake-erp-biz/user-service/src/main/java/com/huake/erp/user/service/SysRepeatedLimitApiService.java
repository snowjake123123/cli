package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ConcurrentHashSet;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.user.dao.SysRepeatedLimitApiMapper;
import com.huake.erp.user.entity.SysRepeatedLimitApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 针对表【sys_repeated_limit(API防抖提交限制表)】的数据库操作Service实现
 *
 * @author alan
 * @since 2024-03-26
 */
@Slf4j
@Service
public class SysRepeatedLimitApiService extends ServiceImpl<SysRepeatedLimitApiMapper, SysRepeatedLimitApi> {


    private static final Set<String> API_MAP = new ConcurrentHashSet<>();

    /**
     * 将API列表加载到缓存中。
     * 此方法从数据库中加载所有API名称，并将它们添加到全局API映射中，以便后续可以快速访问。
     */
    public void loadApi2Cache() {
        List<String> limitApiList = baseMapper.loadAllApi();
        if (CollUtil.isNotEmpty(limitApiList)) {
            API_MAP.addAll(limitApiList);
        }
    }

    /**
     * 检查给定的URI是否包含在预定义的API映射中。
     *
     * @param uri 需要检查的URI字符串。
     * @return 如果给定的URI与API映射中的任何一个URI匹配，则返回true，否则返回false。
     */
    public Boolean containsUrl(String uri) {
        for (String api : API_MAP) {
            if (matchUri(api, uri)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchUri(String uriTemplate, String uriToMatch) {
        // 将URI模板中的占位符转换为正则表达式 假设占位符是{}
        String regex = uriTemplate.replaceAll("\\{.*?\\}", "([^/]+)");
        regex = "^" + regex + "$"; // 正则表达式的开始和结束锚点

        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(uriToMatch);
        return matcher.matches();
    }

    public static void main(String[] args) {
        String api = "/product/base/update";
        String a = "product/base/update";
        String b = "/product/base/update";
        System.out.println(matchUri(api, a));
        System.out.println(matchUri(api, b));
    }

}
