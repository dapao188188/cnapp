package com.yunbao.common.utils;

import android.content.Intent;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.yunbao.common.fragment.ProcessFragment;
import com.yunbao.common.interfaces.ActivityResultCallback;

import java.util.List;

/**
 * startActivityForResult回调
 */
public class ActivityResultUtil {

    public static void startActivityForResult(FragmentActivity activity, Intent intent, ActivityResultCallback callback) {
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
        processFragment.startActivityForResult(intent, callback);
    }

}
