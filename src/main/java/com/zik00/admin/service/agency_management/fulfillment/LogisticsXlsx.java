package com.zik00.admin.service.agency_management.fulfillment;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import javax.xml.stream.*;

/** Bounded, data-only XLSX. No macros, formulas, external links or XML entities. */
public final class LogisticsXlsx {
    private LogisticsXlsx(){}
    private static final int MAX_BYTES=8_000_000;
    private static String xml(String value){return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]","");}
    private static String column(int i){String s="";for(int v=i+1;v>0;v=(v-1)/26)s=(char)('A'+(v-1)%26)+s;return s;}
    public static byte[] write(List<List<String>> rows){
        if(rows.size()>10001)throw new IllegalArgumentException("한 번에 10,000행까지 내보낼 수 있습니다.");
        try(var bytes=new ByteArrayOutputStream();var zip=new ZipOutputStream(bytes,StandardCharsets.UTF_8)){
            put(zip,"[Content_Types].xml","<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>");
            put(zip,"_rels/.rels","<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            put(zip,"xl/workbook.xml","<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Orders\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            put(zip,"xl/_rels/workbook.xml.rels","<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>");
            var sheet=new StringBuilder("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");int number=0;
            for(var row:rows){number++;sheet.append("<row r=\"").append(number).append("\">");for(int i=0;i<row.size();i++)sheet.append("<c r=\"").append(column(i)).append(number).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(xml(row.get(i)==null?"":row.get(i))).append("</t></is></c>");sheet.append("</row>");}
            put(zip,"xl/worksheets/sheet1.xml",sheet.append("</sheetData></worksheet>").toString());zip.finish();return bytes.toByteArray();
        }catch(IOException e){throw new IllegalArgumentException("엑셀을 생성하지 못했습니다.");}
    }
    private static void put(ZipOutputStream zip,String name,String content)throws IOException{zip.putNextEntry(new ZipEntry(name));zip.write(content.getBytes(StandardCharsets.UTF_8));zip.closeEntry();}
    private static XMLStreamReader reader(byte[] bytes)throws XMLStreamException{var factory=XMLInputFactory.newFactory();factory.setProperty(XMLInputFactory.SUPPORT_DTD,false);factory.setProperty("javax.xml.stream.isSupportingExternalEntities",false);factory.setXMLResolver((a,b,c,d)->{throw new XMLStreamException("External XML is not allowed");});return factory.createXMLStreamReader(new ByteArrayInputStream(bytes));}
    public static List<List<String>> read(byte[] file){
        if(file.length<4||file.length>3_000_000)throw new IllegalArgumentException("3MB 이하의 .xlsx 파일을 선택하세요.");
        try(var zip=new ZipInputStream(new ByteArrayInputStream(file),StandardCharsets.UTF_8)){
            Map<String,byte[]> entries=new HashMap<>();int total=0,count=0;ZipEntry entry;
            while((entry=zip.getNextEntry())!=null){String name=entry.getName();String lower=name.toLowerCase(Locale.ROOT);if(++count>100||name.contains("..")||name.contains("\\")||lower.endsWith("vbaproject.bin")||lower.contains("externallinks")||(name.startsWith("xl/worksheets/sheet")&&name.endsWith(".xml")&&!name.equals("xl/worksheets/sheet1.xml")))throw new IllegalArgumentException("기본 양식의 단일 시트를 사용하세요. 매크로·외부 연결은 허용하지 않습니다.");
                var data=zip.readNBytes(MAX_BYTES-total+1);total+=data.length;if(total>MAX_BYTES||entries.put(name,data)!=null)throw new IllegalArgumentException();}
            for(var item:entries.entrySet())if(item.getKey().endsWith(".rels")){var links=reader(item.getValue());while(links.hasNext()){int event=links.next();if(event==XMLStreamConstants.DTD)throw new IllegalArgumentException();if(event==XMLStreamConstants.START_ELEMENT&&"External".equalsIgnoreCase(links.getAttributeValue(null,"TargetMode")))throw new IllegalArgumentException("외부 연결이 있는 엑셀은 등록할 수 없습니다.");}links.close();}
            byte[] sheet=entries.get("xl/worksheets/sheet1.xml");if(sheet==null)throw new IllegalArgumentException();
            List<String> shared=new ArrayList<>();byte[] strings=entries.get("xl/sharedStrings.xml");
            if(strings!=null){var r=reader(strings);StringBuilder text=null;while(r.hasNext()){int event=r.next();if(event==XMLStreamConstants.DTD)throw new IllegalArgumentException();if(event==XMLStreamConstants.START_ELEMENT){if(r.getLocalName().equals("si"))text=new StringBuilder();else if(r.getLocalName().equals("t")&&text!=null)text.append(r.getElementText());}else if(event==XMLStreamConstants.END_ELEMENT&&r.getLocalName().equals("si")){shared.add(text.toString());text=null;if(shared.size()>10000)throw new IllegalArgumentException();}}r.close();}
            var r=reader(sheet);List<List<String>> rows=new ArrayList<>();List<String> row=null;String type="",value="";int col=-1;
            while(r.hasNext()){int event=r.next();if(event==XMLStreamConstants.DTD)throw new IllegalArgumentException();
                if(event==XMLStreamConstants.START_ELEMENT)switch(r.getLocalName()){
                    case "row"->{row=new ArrayList<>();if(rows.size()>=1001)throw new IllegalArgumentException("일괄 등록은 한 번에 1,000행까지 가능합니다.");}
                    case "c"->{String ref=r.getAttributeValue(null,"r");if(row==null||ref==null||!ref.matches("[A-Z]{1,2}[1-9][0-9]*"))throw new IllegalArgumentException();col=0;for(char c:ref.replaceAll("[0-9]","").toCharArray())col=col*26+c-'A'+1;col--;if(col>19||col<row.size())throw new IllegalArgumentException();type=Objects.toString(r.getAttributeValue(null,"t"),"");value="";}
                    case "f"->throw new IllegalArgumentException("수식이 있는 파일은 등록할 수 없습니다. 값으로 붙여넣어 주세요.");
                    case "v","t"->{value+=r.getElementText();if(value.length()>4000)throw new IllegalArgumentException();}
                }
                else if(event==XMLStreamConstants.END_ELEMENT){if(r.getLocalName().equals("c")){while(row.size()<=col)row.add("");row.set(col,"s".equals(type)?shared.get(Integer.parseInt(value)):value);}else if(r.getLocalName().equals("row")){rows.add(row);row=null;}}
            }r.close();return rows;
        }catch(IllegalArgumentException e){throw e;}catch(Exception invalid){throw new IllegalArgumentException("유효한 기본 양식의 .xlsx 파일인지 확인하세요. 매크로·외부 연결은 허용하지 않습니다.");}
    }
}
