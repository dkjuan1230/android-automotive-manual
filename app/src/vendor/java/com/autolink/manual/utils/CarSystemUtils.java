package com.autolink.manual.utils;


import android.os.SystemProperties;
import android.util.Log;

public class CarSystemUtils {

    /**
     * 是否为增程车
     *
     * @return
     */
    public static boolean isExtendedRangeVehicle() {
//        if (CommonData.TEST_MODE) {
//            return true;
//        }
        // 0:纯电 1：增程
        String value = SystemProperties.get("ro.vendor.oem.cfg.motor.type", "0");
        Log.d("CarSystemUtils","isExtendedRangeVehicle value= " + value);
        return value.equals("1");
    }
}