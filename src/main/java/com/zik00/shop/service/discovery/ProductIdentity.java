package com.zik00.shop.service.discovery;
public final class ProductIdentity {
 private ProductIdentity(){}
 public static String gtin(String value){
  if(value==null||!value.matches("[0-9]{8}|[0-9]{12,14}"))return null;int sum=0,weight=3;for(int i=value.length()-2;i>=0;i--){sum+=(value.charAt(i)-'0')*weight;weight=weight==3?1:3;}if((10-sum%10)%10!=value.charAt(value.length()-1)-'0')return null;return "0".repeat(14-value.length())+value;
 }
}
