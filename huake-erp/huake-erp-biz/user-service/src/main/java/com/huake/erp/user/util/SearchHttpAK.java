/**
 * 默认：
 */

package com.huake.erp.user.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.user.entity.IpLocation;
import org.codehaus.jettison.json.JSONObject;
import org.springframework.web.util.UriUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * baidu ip解析
 *
 * @author kimi
 * @since 2024-03-22
 **/
public class SearchHttpAK {

    private static final String URL = "https://api.map.baidu.com/location/ip?";

    private static final String AK = "oFcLTjOH5eFaEmByBLpKSWGiHp7IQUuc";

    public static void main(String[] args) throws Exception {
        //台湾：220.134.110.231
        //香港：36.255.204.0
        //澳门：60.246.49.9
        //新疆：110.153.41.222
        IpLocation location1 = ipResolve("60.246.49.9");
        System.out.println(location1);
    }

    public static IpLocation ipResolve(String ip) throws Exception {
        IpLocation ipLocation = new IpLocation();
        Map<String, String> params = new LinkedHashMap<>();
        params.put("ip", ip);
        params.put("coor", "bd09ll");
        params.put("ak", AK);
        String jsonStr = requestGetAK(URL, params);
        if (CharSequenceUtil.isBlank(jsonStr)) {
            return ipLocation;
        }
        JSONObject jsonObj = new JSONObject(jsonStr);
        JSONObject content = jsonObj.getJSONObject("content");
        JSONObject addressDetail = content.getJSONObject("address_detail");
        ipLocation.setIsp(content.getString("address") == null ? "" : content.getString("address"));
        ipLocation.setCity(addressDetail.getString("city") == null ? "" : addressDetail.getString("city"));
        ipLocation.setProvince(addressDetail.getString("province") == null ? "" : addressDetail.getString("province"));
        return ipLocation;
    }

    /**
     * 默认ak
     * 选择了ak，使用IP白名单校验：
     * 根据您选择的AK已为您生成调用代码
     * 检测到您当前的ak设置了IP白名单校验
     * 您的IP白名单中的IP非公网IP，请设置为公网IP，否则将请求失败
     * 请在IP地址为xxxxxxx的计算发起请求，否则将请求失败
     */
    private static String requestGetAK(String strUrl, Map<String, String> param) throws Exception {
        if (strUrl == null || strUrl.length() <= 0 || param == null || param.size() <= 0) {
            return "";
        }

        StringBuilder queryString = new StringBuilder();
        queryString.append(strUrl);
        for (Map.Entry<?, ?> pair : param.entrySet()) {
            queryString.append(pair.getKey() + "=");
            //    第一种方式使用的 jdk 自带的转码方式  第二种方式使用的 spring 的转码方法 两种均可
            //queryString.append(URLEncoder.encode((String) pair.getValue(), "UTF-8").replace("+", "%20") + "&");
            queryString.append(UriUtils.encode((String) pair.getValue(), "UTF-8") + "&");
        }

        if (!queryString.isEmpty()) {
            queryString.deleteCharAt(queryString.length() - 1);
        }

        java.net.URL url = new URL(queryString.toString());
        URLConnection httpConnection = url.openConnection();
        httpConnection.connect();

        InputStreamReader isr = new InputStreamReader(httpConnection.getInputStream());
        BufferedReader reader = new BufferedReader(isr);
        StringBuilder buffer = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            buffer.append(line);
        }
        reader.close();
        isr.close();
        return buffer.toString();
    }
}