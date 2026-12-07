package vn.goalazo.service.system;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;

public final class CsvData {
    public static final int MAX_BYTES=262144, MAX_ROWS=500;
    private CsvData(){}
    public static List<List<String>> parse(InputStream input,List<String> header)throws IOException {
        byte[] bytes=input.readNBytes(MAX_BYTES+1);
        if(bytes.length>MAX_BYTES)throw new IllegalArgumentException("Tệp vượt quá 256 KB.");
        String text;
        try{text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();}
        catch(CharacterCodingException e){throw new IllegalArgumentException("Tệp CSV phải lưu UTF-8.");}
        if(text.startsWith("\uFEFF"))text=text.substring(1);
        if(text.indexOf('\0')>=0)throw new IllegalArgumentException("Tệp chứa ký tự không hợp lệ.");
        List<List<String>> rows=new ArrayList<>();
        List<String> row=new ArrayList<>();StringBuilder cell=new StringBuilder();
        // 0 unquoted, 1 quoted, 2 after closing quote.
        int state=0;boolean started=false;
        for(int i=0;i<text.length();i++){
            char ch=text.charAt(i);
            if(state==1){
                if(ch=='"'){
                    if(i+1<text.length()&&text.charAt(i+1)=='"'){cell.append('"');i++;}
                    else state=2;
                }else cell.append(ch);
            }else if(ch==','||ch=='\r'||ch=='\n'){
                row.add(cell.toString());cell.setLength(0);state=0;started=false;
                if(row.size()>header.size())throw new IllegalArgumentException("Số cột không đúng mẫu CSV.");
                if(ch!=','){
                    if(ch=='\r'&&i+1<text.length()&&text.charAt(i+1)=='\n')i++;
                    rows.add(List.copyOf(row));row.clear();
                    if(rows.size()>MAX_ROWS+1)throw new IllegalArgumentException("Tối đa 500 dòng dữ liệu mỗi lần nhập.");
                }
            }else if(state==2)throw new IllegalArgumentException("Ký tự sau dấu ngoặc kép không hợp lệ.");
            else if(ch=='"'){
                if(started)throw new IllegalArgumentException("Dấu ngoặc kép trong CSV không hợp lệ.");
                state=1;started=true;
            }else{cell.append(ch);started=true;}
            if(cell.length()>10000)throw new IllegalArgumentException("Ô dữ liệu quá dài.");
        }
        if(state==1)throw new IllegalArgumentException("Thiếu dấu đóng ngoặc kép trong CSV.");
        if(started||state==2||!row.isEmpty()){row.add(cell.toString());rows.add(List.copyOf(row));}
        if(rows.size()<2||rows.size()>MAX_ROWS+1||!rows.get(0).equals(header))throw new IllegalArgumentException("Tệp không đúng tiêu đề mẫu hoặc không có dữ liệu (1–500 dòng).");
        for(int i=1;i<rows.size();i++)if(rows.get(i).size()!=header.size())throw new IllegalArgumentException("Dòng "+(i+1)+": số cột không hợp lệ.");
        return List.copyOf(rows.subList(1,rows.size()));
    }
    public static String line(List<String> row){
        return row.stream().map(CsvData::cell).reduce((a,b)->a+","+b).orElse("")+"\r\n";
    }
    private static String cell(String value){
        String s=Objects.toString(value,"");
        String check=s.stripLeading();
        // Excel and other spreadsheets must not execute user-controlled formulas.
        if((!check.isEmpty()&&"=+-@".indexOf(check.charAt(0))>=0)||s.startsWith("\t")||s.startsWith("\r")||s.startsWith("\n"))s="'"+s;
        return "\""+s.replace("\"","\"\"")+"\"";
    }
}
