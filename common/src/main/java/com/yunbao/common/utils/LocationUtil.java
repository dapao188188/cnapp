package com.yunbao.common.utils;


import android.Manifest;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;

import androidx.core.content.ContextCompat;

import com.yunbao.common.CommonAppConfig;
import com.yunbao.common.CommonAppContext;
import com.yunbao.common.event.LocationCityEvent;
import com.yunbao.common.event.LocationEvent;
import com.yunbao.common.http.CommonHttpUtil;

import org.greenrobot.eventbus.EventBus;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class LocationUtil {
    private static final String TAG = "定位";
    private static LocationUtil sInstance;
    private final LocationManager mLocationManager;

    private LocationUtil() {
        mLocationManager = (LocationManager) CommonAppContext.getInstance().getSystemService(CommonAppContext.LOCATION_SERVICE);
    }

    public static LocationUtil getInstance() {
        if (sInstance == null) {
            synchronized (LocationUtil.class) {
                if (sInstance == null) {
                    sInstance = new LocationUtil();
                }
            }
        }
        return sInstance;
    }


    private final LocationListener mLocationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            if (location == null) {
                return;
            }
            final double lng = location.getLongitude();//经度
            final double lat = location.getLatitude();//纬度
            LogUtil.e(TAG, "获取经纬度成功------>经度：" + lng + "，纬度：" + lat);
            CommonAppConfig.getInstance().setLngLat(lng, lat);
            EventBus.getDefault().post(new LocationEvent(lng, lat));

            // 反向地理编码（移除腾讯定位/腾讯地图SDK后，改用系统 Geocoder）
            new Thread(() -> reverseGeocodeAndUpdate(lng, lat)).start();
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }

        @Override
        public void onProviderEnabled(String provider) {
        }

        @Override
        public void onProviderDisabled(String provider) {
        }
    };

    private void reverseGeocodeAndUpdate(double lng, double lat) {
        try {
            Geocoder geocoder = new Geocoder(CommonAppContext.getInstance(), Locale.getDefault());
            List<Address> list = geocoder.getFromLocation(lat, lng, 1);
            if (list == null || list.isEmpty()) {
                return;
            }
            Address address = list.get(0);
            String province = address.getAdminArea();
            String city = address.getLocality();
            if (city == null) {
                city = address.getSubAdminArea();
            }
            String district = address.getSubLocality();
            if (district == null) {
                district = address.getSubAdminArea();
            }
            if (province == null) province = "";
            if (city == null) city = "";
            if (district == null) district = "";

            CommonAppConfig.getInstance().setLocationInfo(lng, lat, province, city, district);
            if (!city.isEmpty()) {
                EventBus.getDefault().post(new LocationCityEvent(city));
                CommonHttpUtil.updateCity(city);
            }
        } catch (IOException ignored) {
        } catch (Exception ignored) {
        }
    }


    //启动定位
    public void startLocation() {
        if (mLocationManager == null) {
            return;
        }
        // 权限检查
        int fine = ContextCompat.checkSelfPermission(CommonAppContext.getInstance(), Manifest.permission.ACCESS_FINE_LOCATION);
        int coarse = ContextCompat.checkSelfPermission(CommonAppContext.getInstance(), Manifest.permission.ACCESS_COARSE_LOCATION);
        if (fine != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                coarse != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        LogUtil.e(TAG, "开启定位");
        long minTimeMs = 60 * 60 * 1000L; // 1小时
        float minDistance = 50f;
        try {
            if (mLocationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                mLocationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, minTimeMs, minDistance, mLocationListener);
            }
        } catch (Exception ignored) {
        }
        try {
            if (mLocationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                mLocationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, minTimeMs, minDistance, mLocationListener);
            }
        } catch (Exception ignored) {
        }
    }

    //停止定位
    public void stopLocation() {
        if (mLocationManager == null) {
            return;
        }
        try {
            LogUtil.e(TAG, "关闭定位");
            mLocationManager.removeUpdates(mLocationListener);
        } catch (Exception ignored) {
        }
    }

}
