package com.yunbao.common.utils;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.yunbao.common.fragment.ProcessFragment;
import com.yunbao.common.interfaces.PermissionCallback;

import java.util.List;

/**
 * 申请权限
 */
public class PermissionUtil {

    public static void request(FragmentActivity activity, PermissionCallback callback, String... permission) {
        ProcessFragment processFragment = null;
        FragmentManager fragmentManager = activity.getSupportFragmentManager();
        List<Fragment> list = fragmentManager.getFragments();
        if (list != null && list.size() > 0) {
            for (Fragment fragment : list) {
                if (fragment != null && fragment instanceof ProcessFragment) {
                    processFragment = (ProcessFragment) fragment;
                    break;
                }
            }
        }
        if (processFragment == null) {
            processFragment = new ProcessFragment();
            FragmentTransaction tx = fragmentManager.beginTransaction();
            // 兼容：部分机型/场景（如从相册/相机返回）会触发 stateSaved，commitNow 可能抛异常导致闪退
            try {
                tx.add(processFragment, "ProcessFragment").commitAllowingStateLoss();
                fragmentManager.executePendingTransactions();
            } catch (Exception ignore) {
                // best-effort
            }
        }
        processFragment.requestPermissions(callback, permission);
    }

}
