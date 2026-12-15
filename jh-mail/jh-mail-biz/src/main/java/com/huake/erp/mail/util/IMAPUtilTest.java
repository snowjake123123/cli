package com.huake.erp.mail.util;

import javax.mail.Folder;
import javax.mail.Session;
import javax.mail.Store;
import java.util.ArrayList;
import java.util.List;

/**
 * IMAP工具类
 *
 * @author xiaokang
 * @since 2025-08-23
 */
public class IMAPUtilTest {

    /**
     * 递归获取指定文件夹及其所有子文件夹
     *
     * @param folder 当前文件夹
     * @return 所有文件夹的集合
     * @throws Exception 邮件异常
     */
    public static List<Folder> getAllFoldersRecursive(Folder folder) throws Exception {
        List<Folder> allFolders = new ArrayList<>();

        // 获取当前文件夹的所有子文件夹
        Folder[] subFolders = folder.list();

        // 将当前文件夹添加到列表中
        allFolders.add(folder);

        // 递归获取子文件夹
        for (Folder subFolder : subFolders) {
            allFolders.addAll(getAllFoldersRecursive(subFolder));
        }

        return allFolders;
    }

    /**
     * 打印指定邮箱账户的所有文件夹及其子文件夹
     *
     * @param store 邮箱的连接对象
     * @throws Exception 邮件异常
     */
    public static void printAllFoldersRecursive(Store store) throws Exception {
        // 获取邮箱根文件夹
        Folder rootFolder = store.getDefaultFolder();

        // 递归获取所有文件夹
        List<Folder> allFolders = getAllFoldersRecursive(rootFolder);

        // 打印所有文件夹
        System.out.println("邮箱中的所有文件夹及子文件夹：");
        for (Folder folder : allFolders) {
            System.out.println("文件夹名称: " + folder.getFullName());
        }
    }

    // 测试用例
    public static void main(String[] args) {
        try {
            // 假设已经连接到 IMAP 邮箱
            Session session = Session.getDefaultInstance(System.getProperties());
            Store store = session.getStore("imap");
            store.connect("imap.263.net", "sunxk@263.net", "****");

            // 打印所有文件夹及子文件夹
            printAllFoldersRecursive(store);

            // 关闭连接
            store.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
