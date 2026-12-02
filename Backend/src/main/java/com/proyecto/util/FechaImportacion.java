package com.proyecto.util;
import java.time.LocalDate;
import java.util.regex.Pattern;
public final class FechaImportacion {
    private FechaImportacion() {}
    public static LocalDate interpretar(String valor,String orden){
        String s=valor.strip();
        var iso=Pattern.compile("^(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})$").matcher(s);
        if(iso.matches())return LocalDate.of(Integer.parseInt(iso.group(1)),Integer.parseInt(iso.group(2)),Integer.parseInt(iso.group(3)));
        var local=Pattern.compile("^(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{4})$").matcher(s);
        if(!local.matches())throw new IllegalArgumentException("Fecha no reconocida");
        int a=Integer.parseInt(local.group(1)), b=Integer.parseInt(local.group(2)), y=Integer.parseInt(local.group(3));
        if("DMY".equals(orden))return LocalDate.of(y,b,a);
        if("MDY".equals(orden))return LocalDate.of(y,a,b);
        if(a>12 || a==b)return LocalDate.of(y,b,a);
        if(b>12)return LocalDate.of(y,a,b);
        throw new IllegalArgumentException("Fecha ambigua");
    }
}
