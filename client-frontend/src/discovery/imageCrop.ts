import {uiText} from "../i18n/text";
export function imageCrop(width:number,height:number,crop:{x:number;y:number;size:number}){
 if(![width,height,crop.x,crop.y,crop.size].every(Number.isFinite)||width<1||height<1||width*height>20000000||crop.size<=0||crop.size>100||crop.x<0||crop.y<0||crop.x+crop.size>100||crop.y+crop.size>100)throw new Error(uiText("画像の検索範囲を確認してください。 / 이미지 검색 영역을 확인해주세요."));
 const sw=width*crop.size/100,sh=height*crop.size/100,scale=Math.min(1,768/Math.max(sw,sh));
 return {sx:width*crop.x/100,sy:height*crop.y/100,sw,sh,width:Math.max(1,Math.round(sw*scale)),height:Math.max(1,Math.round(sh*scale))};
}
