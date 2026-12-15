package com.huake.erp.system.menu;

import com.huake.erp.common.tools.util.RsaUtil;
import org.junit.Test;

public class TestKb {
    private static final String privateKey = "MIICeAIBADANBgkqhkiG9w0BAQEFAASCAmIwggJeAgEAAoGBAJmPovcOU1HA59WHbC0TLHug2ZEqnafQAprk/4RSOt48iIgV5QpbCQtX7OQ2VR+2BARF7NnxIT6vSsRxnt6jum+UhBuqAjMWpSigKtlhiGKR7qBMhd/LYBJ5Fd98FLuDpC4zv4VovvZJB5UbvNYUJiSWbmIP8kogDtGs+xQTg2P9AgMBAAECgYEAgVCBJtWsensdgCaDhU3RNubUcLfXfdrgZroTJsXshvuo6hiuAVN6QVAw0Fmkw4iOx15vP3UczuHk75rS86AjPbzALDP2MG74ZE9TlrMAII2v0tOtql6GAjBom2WutfhVvKtXtGMtvhJIvEWSmSOXNDXo0ygYVpQoicl202yi6EECQQD/WpZa3XidXPIcQSI1sWhvR5MzF4BOJVSjPJ82BILrxZBNQRJIrshjnwJu6Jub2v8TSrV49ePGV5w0E3KW9UbxAkEAmfMcMD5wOQ1X1fAZHggL3D78ftVavjW+Eeo18THnUezoh9BKNWoCZSlFny7Oywavr7+oAKkM2wQosWLiOuTlzQJBALEKn4A0WTHRhVMtnYhYji3JFDeyLZUAsOPUXhZXnmXVPi0x1nlqJSlcz5UR1QGEHqHDhHpvERMtHvHEIgij2iECQGAG26tgFwIPR52jwRcRb8x24Wp/zLVesmtcSz9ioGZivvyQOOmucUYGg23ydX0Ac6/NfY7D48fthTB4fKK9ynUCQQCbdpjaQLbjRWHYT7aaOqsa0xe0Q5JrIFexX/eiOdNrUIrUNTRjQFVn0ZFw+asRcEBA9AIQeQ18qQB0nZF9kbFG";
    private static final String publicKey = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCZj6L3DlNRwOfVh2wtEyx7oNmRKp2n0AKa5P+EUjrePIiIFeUKWwkLV+zkNlUftgQERezZ8SE+r0rEcZ7eo7pvlIQbqgIzFqUooCrZYYhike6gTIXfy2ASeRXffBS7g6QuM7+FaL72SQeVG7zWFCYklm5iD/JKIA7RrPsUE4Nj/QIDAQAB";

    @Test
    public void desc() {
        String password = "WxsyvC74PcoCj7EAoPvFtoMrPY/kYlScU5/L9qvt9Cg1rdwZQCnysa5pB27BP5/y8E4Ab4q1MQ+0JzOjMi4Zxx5KN8dCFsfJNUUWonwGntExXjRYaaDv54OMn8uDF7b+jYaDB+a8+CixwRVNePpmbbbjHjgjIzlRkVDSNaDSBT8=";
        String rawPlaintext = RsaUtil.decrypt(password, privateKey);
        System.out.println(rawPlaintext);
    }


    @Test
    public void strTest() {
        String str = "abc";
        aa(str);
        System.out.println(str);
    }

    private void aa(String str) {
        str = "dce";
    }
}
