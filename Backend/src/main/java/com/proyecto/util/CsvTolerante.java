package com.proyecto.util;

import java.nio.*;
import java.nio.charset.*;
import java.util.*;


public final class CsvTolerante {
    private CsvTolerante() {}
    private record Registro(int linea, List<String> celdas, String error, String original) {}
    private record Cabecera(char separador, int indice, int puntos) {}

    public static List<Map<String,String>> leer(byte[] bytes, String separador, int maxFilas) {
        String texto = decodificar(bytes);
        if (texto.indexOf(0) >= 0) throw new IllegalArgumentException("Codificacion binaria o no reconocida");
        if (texto.startsWith("\uFEFF")) texto = texto.substring(1);

        String primera = texto.lines().findFirst().orElse("").strip();
        boolean directiva = primera.matches("(?i)sep=[,;|\\t]");
        if (directiva) {
            if (separador == null || separador.equalsIgnoreCase("AUTO")) separador = primera.substring(4);

            int salto = texto.indexOf('\n');
            int retorno = texto.indexOf('\r');
            if (retorno >= 0 && (salto < 0 || retorno < salto)) salto = retorno;
            if (salto >= 0 && texto.charAt(salto)=='\r' && salto+1<texto.length() && texto.charAt(salto+1)=='\n') salto++;
            if (salto < 0) throw new IllegalArgumentException("Archivo sin encabezados");
            texto = "\n" + texto.substring(salto + 1);
        }
        char[] opciones = {',',';','\t','|'};
        if (separador != null && !separador.equalsIgnoreCase("AUTO") && !separador.isBlank()) {
            if (separador.length()!=1 || ",;\t|".indexOf(separador.charAt(0))<0)
                throw new IllegalArgumentException("Separador no admitido");
            opciones = new char[]{separador.charAt(0)};
        }
        Cabecera mejor = null;
        for (char sep : opciones) {
            List<Registro> muestra = registros(texto,sep,40);
            for (int i=0;i<Math.min(20,muestra.size());i++) {
                Registro r=muestra.get(i);
                int n=r.celdas.size();
                if (r.error!=null || n<1 || n>200) continue;
                List<String> columnas=encabezados(r.celdas);
                Map<String,String> mapa=MapeoColumnasImportacion.detectar(columnas);
                boolean nombres=mapa.containsKey("nombreCompleto") ||
                    (mapa.containsKey("primerNombre") && mapa.containsKey("primerApellido"));
                int consistentes=0;
                for(int j=i+1;j<Math.min(muestra.size(),i+6);j++)
                    if(muestra.get(j).error==null && muestra.get(j).celdas.size()==n) consistentes++;

                if(i>0 && !nombres && mapa.size()<2) continue;
                int puntos=(nombres?1000:0)+mapa.size()*100+consistentes+(n>1?10:0)-i*10;
                if(mejor==null || puntos>mejor.puntos) mejor=new Cabecera(sep,i,puntos);
            }
        }
        if(mejor==null) throw new IllegalArgumentException("No se encontro una cabecera legible");
        List<Registro> todos=registros(texto,mejor.separador,maxFilas+mejor.indice+2);
        if(todos.size()-1>maxFilas) throw new IllegalArgumentException("El archivo supera "+maxFilas+" filas");
        List<String> headers=encabezados(todos.get(mejor.indice).celdas);
        List<Map<String,String>> filas=new ArrayList<>();
        for(int i=0;i<todos.size();i++){
            if(i==mejor.indice) continue;
            Registro r=todos.get(i);
            Map<String,String> fila=new LinkedHashMap<>();
            for(int j=0;j<headers.size();j++) fila.put(headers.get(j),j<r.celdas.size()?r.celdas.get(j):"");
            fila.put("__fila",Integer.toString(r.linea));
            String error=r.error;
            if(i<mejor.indice) error="Linea previa a los encabezados; no importada";
            else if(r.celdas.equals(todos.get(mejor.indice).celdas)) error="Encabezado repetido; no importado";
            else if(error==null && r.celdas.size()!=headers.size()) error="Cantidad de columnas distinta de la cabecera; no se puede asegurar la alineacion";
            if(error!=null){fila.put("__error",error);fila.put("__original",r.original);}
            filas.add(fila);
        }
        return filas;
    }

    static String decodificar(byte[] b) {
        if(b.length>=2 && (b[0]&255)==255 && (b[1]&255)==254) return new String(b,StandardCharsets.UTF_16LE);
        if(b.length>=2 && (b[0]&255)==254 && (b[1]&255)==255) return new String(b,StandardCharsets.UTF_16BE);

        int pares=0,impares=0,n=Math.min(b.length,512);
        for(int i=0;i<n;i++) if(b[i]==0){if(i%2==0)pares++;else impares++;}
        if(n>=8 && b.length%2==0){
            if(impares>n/5 && pares==0) return new String(b,StandardCharsets.UTF_16LE);
            if(pares>n/5 && impares==0) return new String(b,StandardCharsets.UTF_16BE);
        }
        try{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(b)).toString();}
        catch(CharacterCodingException e){return new String(b,Charset.forName("windows-1252"));}
    }

    private static List<String> encabezados(List<String> originales){
        List<String> limpios=new ArrayList<>();
        Map<String,Integer> conteos=new HashMap<>();
        for(String s:originales){
            String v=s.strip().replace("\u00A0"," ").strip();
            limpios.add(v);
            conteos.merge(clave(v),1,Integer::sum);
        }
        List<String> salida=new ArrayList<>();
        Set<String> usados=new HashSet<>();
        for(int i=0;i<limpios.size();i++){
            String v=limpios.get(i);
            if(v.isBlank() || v.startsWith("__")) v="Columna "+(i+1);
            else if(conteos.get(clave(v))>1) v=v+" [columna "+(i+1)+"]";
            while(!usados.add(v)) v=v+" [columna "+(i+1)+"]";
            salida.add(v);
        }
        return salida;
    }
    private static String clave(String s){
        return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
    }



    private static List<Registro> registros(String texto,char sep,int limite){
        List<Registro> out=new ArrayList<>();
        List<String> cells=new ArrayList<>();
        StringBuilder cell=new StringBuilder();
        int estado=0,linea=1,inicio=1,offset=0;
        String error=null;
        for(int i=0;i<=texto.length();i++){
            boolean fin=i==texto.length();
            char c=fin?'\n':texto.charAt(i);
            boolean nl=c=='\n'||c=='\r';
            if(estado==1 && !fin){
                if(c=='"'){
                    if(i+1<texto.length()&&texto.charAt(i+1)=='"'){cell.append('"');i++;}
                    else estado=2;
                } else if(nl){
                    cell.append('\n');
                    if(c=='\r'&&i+1<texto.length()&&texto.charAt(i+1)=='\n')i++;
                    linea++;
                }else cell.append(c);
                continue;
            }
            if(fin && estado==1) error="Comilla sin cerrar; limites de las filas posteriores no verificables";
            if(nl||fin){
                if(cells.size()<201)cells.add(cell.toString());
                if(cells.size()>200)error="La fila supera 200 columnas";
                if(!fin||offset<texto.length()){
                    if(error!=null||cells.size()>1||!cells.get(0).isBlank()){
                        out.add(new Registro(inicio,List.copyOf(cells),error,texto.substring(offset,i)));
                        if(out.size()>=limite)return out;
                    }
                }
                if(!fin&&c=='\r'&&i+1<texto.length()&&texto.charAt(i+1)=='\n')i++;
                linea++;inicio=linea;offset=i+1;cells=new ArrayList<>();cell.setLength(0);estado=0;error=null;
            }else if(c==sep){
                if(cells.size()<201)cells.add(cell.toString());
                if(cells.size()>200)error="La fila supera 200 columnas";
                cell.setLength(0);estado=0;
            }else if(estado==2){
                if(!Character.isWhitespace(c)){error="Caracter inesperado despues de comilla de cierre";cell.append(c);estado=0;}
            }else if(c=='"'){
                if(cell.toString().isBlank()){cell.setLength(0);estado=1;}
                else {error="Comilla inesperada dentro de campo sin delimitar";cell.append(c);}
            }else cell.append(c);
        }
        return out;
    }
}
