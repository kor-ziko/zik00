import {WarehouseDialog} from '../../agency_management/warehouse/WarehousePage';
import {WarehouseOrderLookup} from '../../agency_management/warehouse/WarehouseOrderLookup';
import { ImagePlus, Search, Send, X } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { boardApi, type InquiryDetail, type InquirySummary } from '../../../api/boardManagement';
import { AgencyPageHeader } from '../../agency_management/AgencyManagementNav';
import { BoardPageHeader } from '../BoardManagementNav';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';

export function OneToOneInquiryPage({agencyOnly = false,embedded=false,searchQuery}: {agencyOnly?: boolean;embedded?:boolean;searchQuery?:string}) {
  const [items, setItems] = useState<InquirySummary[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [detail, setDetail] = useState<InquiryDetail | null>(null);
  const [query, setQuery] = useState('');
  const effectiveQuery=searchQuery??query;
  const [requestType,setRequestType]=useState('ALL');
  const [requestDate,setRequestDate]=useState('');
  const [status, setStatus] = useState('ALL');
  const [reply, setReply] = useState('');
  const [images, setImages] = useState<File[]>([]);
  const [sending, setSending] = useState(false);
  const [message, setMessage] = useState('');
  const filtered = useMemo(() => items.filter((item) => (status === 'ALL' || (status === 'ANSWERED') === item.answered) && `${item.inquiryId} ${item.memberId} ${item.memberName} ${item.title}`.toLowerCase().includes(effectiveQuery.toLowerCase().trim()) && (!agencyOnly || ((!requestDate || item.createdAt.slice(0,10).replace(/\./g,'-')===requestDate) && (requestType==='ALL' || item.title.startsWith(requestType==='BID'?'[입찰 요청] ':'[구매대행 요청] '))))), [items, effectiveQuery, status, agencyOnly, requestDate, requestType]);

  useEffect(() => { void load(); }, []);
  useAdminPageRefresh(load);
  async function load() { try { const all = await boardApi.inquiries(); const data = agencyOnly ? all.filter(item => isAgencyRequest(item.title)) : all; setItems(data); setSelectedId((current) => data.some((item) => item.inquiryId === current) ? current : agencyOnly ? null : data[0]?.inquiryId ?? null); } catch (e) { showError(e); } }
  useEffect(() => {
    let active = true;
    setDetail(null);
    setReply('');
    setImages([]);
    setMessage('');
    if (selectedId) boardApi.inquiry(selectedId).then(value => { if (active) setDetail(value); })
      .catch(error => { if (active) showError(error); });
    return () => { active = false; };
  }, [selectedId]);
  function showError(error: unknown) { setMessage(error instanceof Error ? error.message : '요청을 처리하지 못했습니다.'); }
  async function sendReply() { if (!detail || !reply.trim() || sending) return; setSending(true); try { const updated = await boardApi.replyInquiry(detail.inquiryId, reply, images); setDetail(updated); setReply(''); setImages([]); setItems((all) => all.map((item) => item.inquiryId === updated.inquiryId ? { ...item, answered: true, commentCount: updated.comments.length } : item)); } catch (e) { showError(e); } finally { setSending(false); } }

  const detailPanel=detail ? <div className="board-editor inquiry-detail">
    <header><div><span className={`inquiry-status ${detail.answered ? 'done' : ''}`}>{detail.answered ? '답변 완료' : '답변 대기'}</span><h2>{detail.title}</h2><p>{detail.memberName} · {detail.memberEmail ?? '이메일 없음'} · {detail.createdAt}</p></div></header>
    <article className="inquiry-body"><p>{detail.content}</p>{agencyOnly&&sourceLink(detail.content)&&<a href={sourceLink(detail.content)} target="_blank" rel="noreferrer">원본 상품 열기 ↗</a>}<ImageList images={detail.images}/></article>
    {agencyOnly&&<WarehouseOrderLookup key={detail.inquiryId} memberId={detail.memberId} serviceType="PURCHASE" title="이 회원의 구매 주문서·오더넘버 관리"/>}
    <div className="inquiry-comments">{detail.comments.map(item=><article key={item.commentId} className={item.writerType==='ADMIN'?'admin-reply':''}><div><strong>{item.writerName}</strong><time>{item.createdAt}</time></div><p>{item.content}</p><ImageList images={item.images}/></article>)}</div>
    <section className="inquiry-reply"><h3>관리자 답변</h3><textarea rows={5} maxLength={2000} value={reply} onChange={e=>setReply(e.target.value)} placeholder="답변을 입력하세요"/><div className="inquiry-file-row"><label className="admin-secondary-button"><ImagePlus size={16}/>이미지 첨부<input type="file" accept="image/*" multiple hidden onChange={e=>setImages([...images,...Array.from(e.target.files??[])].slice(0,5))}/></label>{images.map((file,index)=><span key={`${file.name}-${index}`}>{file.name}<button title="첨부 삭제" onClick={()=>setImages(images.filter((_,i)=>i!==index))}><X size={13}/></button></span>)}</div><button className="admin-primary-button" disabled={!reply.trim()||sending} onClick={sendReply}><Send size={16}/>답변 등록</button></section>
  </div> : <div className="board-empty-detail">확인할 문의를 선택하세요.</div>;
  return (
    <section className={embedded?'agency-pending-requests':'admin-page'}>
      {agencyOnly && <p>회원이 보낸 상품, 희망 금액과 첨부를 확인하세요. 답변은 회원의 마이페이지 1:1 문의에 표시됩니다.</p>}
      {embedded?<h2>결제 전 구매·입찰 요청</h2>:agencyOnly ? <AgencyPageHeader title="구매·입찰 요청"/> : <BoardPageHeader title="1:1문의 관리" description="회원 문의 내용과 첨부 이미지를 확인하고 답변합니다." />}
      {agencyOnly ? <>
        <div className="member-toolbar">
          {!embedded&&<label className="admin-search-box"><Search size={17}/><input aria-label="구매 입찰 요청 검색" maxLength={100} value={query} onChange={e=>setQuery(e.target.value)} placeholder="요청번호 / 회원번호 / 회원명 / 상품·제목 검색"/></label>}
          <select aria-label="요청 유형" value={requestType} onChange={e=>setRequestType(e.target.value)}><option value="ALL">구매·입찰 전체</option><option value="PURCHASE">구매대행</option><option value="BID">입찰</option></select>
          <input aria-label="요청일" type="date" value={requestDate} onChange={e=>setRequestDate(e.target.value)}/>
          <select aria-label="요청 처리 상태" value={status} onChange={e=>setStatus(e.target.value)}><option value="ALL">전체 상태</option><option value="PENDING">답변 대기</option><option value="ANSWERED">답변 완료</option></select>
        </div>
        <div className="member-table-panel"><table className="member-data-table"><thead><tr><th>요청일</th><th>요청번호</th><th>유형</th><th>회원</th><th>상품·요청 제목</th><th>첨부</th><th>진행 상태</th><th>작업</th></tr></thead><tbody>{filtered.map(item=><tr key={item.inquiryId}><td>{item.createdAt}</td><td>#{item.inquiryId}</td><td>{item.title.startsWith('[입찰 요청] ')?'입찰':'구매대행'}</td><td>{item.memberName}<small>회원 #{item.memberId}</small></td><td>{item.title.replace(/^\[(입찰 요청|구매대행 요청)\] /,'')}</td><td>{item.imageCount}개</td><td>{item.answered?'답변 완료':'답변 대기'}</td><td><button onClick={()=>setSelectedId(item.inquiryId)}>상세·주문서 관리</button></td></tr>)}{!filtered.length&&<tr><td colSpan={8}>검색 조건에 맞는 요청이 없습니다.</td></tr>}</tbody></table></div>
        {selectedId&&<WarehouseDialog title={'구매·입찰 요청 #'+selectedId} close={()=>{if(!sending)setSelectedId(null);}}>{detail?detailPanel:<p role="status">요청 정보를 불러오고 있습니다.</p>}{message&&<p role="alert">{message}</p>}</WarehouseDialog>}
      </> : <div className="board-workspace inquiry-workspace">
        <aside className="board-list-panel">
          <div className="board-search"><Search size={16} /><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="회원 또는 제목 검색" /></div>
          <select className="board-status-filter" value={status} onChange={(e) => setStatus(e.target.value)}><option value="ALL">전체 문의</option><option value="PENDING">답변 대기</option><option value="ANSWERED">답변 완료</option></select>
          <div className="board-list">{filtered.map((item) => <button key={item.inquiryId} className={selectedId === item.inquiryId ? 'active' : ''} disabled={sending} onClick={() => setSelectedId(item.inquiryId)}><span>{item.answered ? '답변 완료' : '답변 대기'} · {item.memberName}</span><strong>{item.title}</strong><small>{item.createdAt} · 댓글 {item.commentCount}</small></button>)}{filtered.length === 0 && <p className="board-empty">문의가 없습니다.</p>}</div>
        </aside>
        {detailPanel}
      </div>}
      {message && <p className="board-message" role="alert">{message}</p>}
    </section>
  );
}

function ImageList({ images }: { images: { imageUuid: string; imageUrl: string }[] }) { return images.length ? <div className="inquiry-images">{images.map((image) => <a key={image.imageUuid} href={image.imageUrl} target="_blank" rel="noreferrer"><img src={image.imageUrl} alt="문의 첨부" /></a>)}</div> : null; }

function isAgencyRequest(title: string) {
  return title.startsWith('[입찰 요청] ') || title.startsWith('[구매대행 요청] ');
}

function sourceLink(content: string) {
  const value = content.split('\n').find(line => line.startsWith('상품 URL: '))?.slice('상품 URL: '.length);
  if (!value) return undefined;
  try {
    const url = new URL(value);
    return ['http:', 'https:'].includes(url.protocol) && !url.username && !url.password ? url.href : undefined;
  } catch {
    return undefined;
  }
}
