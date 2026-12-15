package com.huake.erp.common.tools.crypto;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.RsaUtil;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 自定义加密算法
 *
 * @author Liuzy
 * @since 2022-11-12
 */
public class HuakePasswordEncoder implements PasswordEncoder {

    private final String publicKey;
    private final String privateKey;

    /**
     * 构造函数
     *
     * @param privateKey 私有key
     * @param publicKey  公有key
     */
    public HuakePasswordEncoder(String privateKey, String publicKey) {
        this.publicKey = publicKey;
        this.privateKey = privateKey;
    }

    /**
     * 加密编码
     *
     * @param rawPassword 明码
     * @return 加密后的秘闻
     */
    public String encode(CharSequence rawPassword) {
        return RsaUtil.encrypt(rawPassword.toString(), publicKey);
    }

    /**
     * 解密编码
     *
     * @param encodePassword 加密内容
     * @return 解密后的明文密码
     */
    public String decode(CharSequence encodePassword) {
        return RsaUtil.decrypt(encodePassword.toString(), privateKey);
    }

    /**
     * 密码匹配
     *
     * @param rawPassword     the raw password to encode and match
     * @param encodedPassword the encoded password from storage to compare with
     * @return 成功 返回true,否则返回false
     */
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        String rawPlaintext = RsaUtil.decrypt(rawPassword.toString(), privateKey);
        String encPlaintext = RsaUtil.decrypt(encodedPassword, privateKey);
        return CharSequenceUtil.equals(rawPlaintext, encPlaintext);
    }
}
