package com.yunbao.live.utils;

import java.text.DecimalFormat;
import java.text.NumberFormat;

public class NumberUtil {

    public static String formatNumber1( String num ){
        NumberFormat numberFormat = new DecimalFormat("#,###");
        return numberFormat.format(Double.parseDouble(num));
    }

}
