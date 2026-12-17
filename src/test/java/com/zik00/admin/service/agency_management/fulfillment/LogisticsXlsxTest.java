package com.zik00.admin.service.agency_management.fulfillment;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;
import static org.assertj.core.api.Assertions.*;
class LogisticsXlsxTest {
 @Test void workbookRoundTripPreservesLeadingZerosLineBreaksAndFormulaLikeText(){var rows=List.of(List.of("id","tracking","memo"),List.of("12","00123456789012345678","=HYPERLINK(\"https://example.test\")\n<포장>&"));assertThat(LogisticsXlsx.read(LogisticsXlsx.write(rows))).isEqualTo(rows);}
 byte[] workbook(String xml,String extra)throws Exception{var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out)){zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));zip.write(xml.getBytes(StandardCharsets.UTF_8));zip.closeEntry();if(extra!=null){zip.putNextEntry(new ZipEntry(extra));zip.write(new byte[]{1});zip.closeEntry();}}return out.toByteArray();}
 @Test void formulasAreRejected()throws Exception{var file=workbook("<worksheet><sheetData><row><c r='A1'><f>HYPERLINK(\"https://example.test\")</f><v>1</v></c></row></sheetData></worksheet>",null);assertThatThrownBy(()->LogisticsXlsx.read(file)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("수식");}
 @Test void xmlExternalEntitiesAreRejected()throws Exception{var file=workbook("<!DOCTYPE worksheet [<!ENTITY x SYSTEM 'file:///C:/Windows/win.ini'>]><worksheet><sheetData><row><c r='A1' t='inlineStr'><is><t>&x;</t></is></c></row></sheetData></worksheet>",null);assertThatThrownBy(()->LogisticsXlsx.read(file)).isInstanceOf(IllegalArgumentException.class);}
 @Test void macrosExtraSheetsAndTraversalAreRejected()throws Exception{for(String entry:List.of("xl/vbaProject.bin","xl/externalLinks/externalLink1.xml","xl/worksheets/sheet2.xml","../secret")){var bytes=workbook("<worksheet/>",entry);assertThatThrownBy(()->LogisticsXlsx.read(bytes)).isInstanceOf(IllegalArgumentException.class);}}
 @Test void uploadSizeAndRowsAreBounded(){assertThatThrownBy(()->LogisticsXlsx.read(new byte[3000001])).isInstanceOf(IllegalArgumentException.class);var rows=new ArrayList<List<String>>();for(int i=0;i<1002;i++)rows.add(List.of("x"));var file=LogisticsXlsx.write(rows);assertThatThrownBy(()->LogisticsXlsx.read(file)).isInstanceOf(IllegalArgumentException.class);}
 @Test void emptySparseCellsArePreserved()throws Exception{var file=workbook("<worksheet><sheetData><row><c r='A1' t='inlineStr'><is><t>id</t></is></c><c r='E1' t='inlineStr'><is><t>tracking</t></is></c></row></sheetData></worksheet>",null);assertThat(LogisticsXlsx.read(file).getFirst()).containsExactly("id","","","","tracking");}
}
