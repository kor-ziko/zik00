package com.zik00.shop.service.discovery;
import java.util.*;
import java.util.regex.*;
public final class LocalQueryParser {
    private LocalQueryParser(){}
    private static final Map<String,String> WORDS=Map.ofEntries(
      Map.entry("バッグ","가방"),Map.entry("白い","화이트"),Map.entry("白","화이트"),Map.entry("黒い","블랙"),Map.entry("黒","블랙"),
      Map.entry("パーカー","후드"),Map.entry("ジャケット","재킷"),Map.entry("ダウン","패딩"),Map.entry("スニーカー","스니커즈"),
      Map.entry("シューズ","신발"),Map.entry("クッション","쿠션"),Map.entry("化粧水","토너"),Map.entry("美容液","세럼"),Map.entry("口紅","립스틱"),
      Map.entry("ピンク","핑크"),Map.entry("ベージュ","베이지"),Map.entry("青","블루"),Map.entry("緑","그린"),Map.entry("赤","레드"),
      Map.entry("韓国",""),Map.entry("人気",""),Map.entry("以内",""),Map.entry("以下",""),Map.entry("探して",""),Map.entry("欲しい",""));
    public record Parsed(String original,String korean,List<String> terms,Long budgetJpy){}
    private static final Map<String,List<String>> ALIASES=Map.ofEntries(
      Map.entry("가방",List.of("가방","백","bag","バッグ")),Map.entry("화이트",List.of("화이트","white","흰색","아이보리","白")),
      Map.entry("블랙",List.of("블랙","black","검정","黒")),Map.entry("스니커즈",List.of("스니커즈","스니커","sneaker","운동화")),
      Map.entry("신발",List.of("신발","슈즈","shoes","스니커즈","운동화")),Map.entry("의류",List.of("의류","패딩","티셔츠","재킷","후드","셔츠","팬츠","jacket","hoodie")),
      Map.entry("뷰티",List.of("뷰티","세럼","화장","립","쿠션","스킨","크림","토너")));
    public static boolean matches(String text,String term){return ALIASES.getOrDefault(term,List.of(term)).stream().anyMatch(text::contains);}
    public static Parsed parse(String text){
      String original=text==null?"":java.text.Normalizer.normalize(text.strip(),java.text.Normalizer.Form.NFKC);
      if(original.length()>200)throw new IllegalArgumentException("検索語は200文字以内で入力してください。");
      Long budget=null;var m=Pattern.compile("([0-9][0-9,]*)\\s*円").matcher(original);if(m.find())try{budget=Long.parseLong(m.group(1).replace(",",""));}catch(Exception ignored){}
      String normalized=original.replaceAll("[0-9][0-9,]*\\s*円(?:以内|以下)?", " ");
      for(var entry:WORDS.entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<String,String> e)->e.getKey().length()).reversed()).toList())normalized=normalized.replace(entry.getKey()," "+entry.getValue()+" ");
      normalized=normalized.replaceAll("[のでもをにがはと]+", " ").replaceAll("[\\p{P}\\p{S}]+"," ").replaceAll("\\s+"," ").strip();
      var terms=Arrays.stream(normalized.toLowerCase(Locale.ROOT).split("[\\s,]+" )).filter(s->!s.isBlank()).toList();
      return new Parsed(original,normalized,terms,budget);
    }
}
