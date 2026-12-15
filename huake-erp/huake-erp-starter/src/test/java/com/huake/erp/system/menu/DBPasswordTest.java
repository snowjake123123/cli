package com.huake.erp.system.menu;

import org.jasypt.encryption.pbe.StandardPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.EnvironmentPBEConfig;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 用户名及密码测试
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@SuppressWarnings("all")
public class DBPasswordTest {

    @Test
    public void test() {
        StandardPBEStringEncryptor standardPBEStringEncryptor = new StandardPBEStringEncryptor();

        EnvironmentPBEConfig config = new EnvironmentPBEConfig();

        config.setAlgorithm("PBEWithMD5AndDES");          // 加密的算法，这个算法是默认的

        config.setPassword("!@W#E$R%T^Qwe#)+-");                       // 加密的密钥，必须为ASCll码

        standardPBEStringEncryptor.setConfig(config);

        String username = "root";

        String password = "REFb4TZqMd=(";
        String jdbc = "jdbc:mysql://192.168.1.115:3306/erp-dev?useUnicode=true&characterEncoding=utf-8&&useSSL=true&zeroDateTimeBehavior=convertToNull&serverTimezone=Asia/Shanghai";

        String encodeUsername = standardPBEStringEncryptor.encrypt(username);
        String encodePassowrd = standardPBEStringEncryptor.encrypt(password);
        String encodeJdbc = standardPBEStringEncryptor.encrypt(jdbc);

        System.out.println("username encode: " + encodeUsername);
        System.out.println("passowrd encode: " + encodePassowrd);
        System.out.println("jdbc encode: " + encodeJdbc);

    }

    @Test

    public void testDe() throws Exception {

        StandardPBEStringEncryptor standardPBEStringEncryptor = new StandardPBEStringEncryptor();

        EnvironmentPBEConfig config = new EnvironmentPBEConfig();

        config.setAlgorithm("PBEWithMD5AndDES");

        config.setPassword("qweRTyUI!@#$%");

        standardPBEStringEncryptor.setConfig(config);

        String encryptedText = "pKgxkg1S0om/RJf4zVDlig==";

        String plainText = standardPBEStringEncryptor.decrypt(encryptedText);

        System.out.println(plainText);

        BigDecimal bigDecimal = new BigDecimal(10);
        BigDecimal bigDecimal1 = new BigDecimal(3);
        System.out.println(bigDecimal.divide(bigDecimal1, 2, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP));

    }

}
