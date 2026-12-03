(() => {
  const ar = (navigator.language || '').toLowerCase().startsWith('ar');
  const copy = ar ? {
    loading:'جارٍ تحميل طلبك…', missing:'تعذر العثور على رابط التتبع أو انتهت صلاحيته.',
    pending:'قيد الانتظار', progress:'قيد التنفيذ', ready:'جاهز', completed:'مكتمل',
    confirmed:'مؤكد', cancelled:'ملغي', due:'موعد التسليم', updated:'آخر تحديث'
  } : {
    loading:'Loading your order…', missing:'This tracking link is invalid or no longer available.',
    pending:'Pending', progress:'In progress', ready:'Ready', completed:'Completed',
    confirmed:'Confirmed', cancelled:'Cancelled', due:'Due date', updated:'Last updated'
  };
  document.documentElement.lang = ar ? 'ar' : 'en'; document.documentElement.dir = ar ? 'rtl' : 'ltr';
  document.querySelector('#loading').textContent = copy.loading;
  document.querySelectorAll('[data-label]').forEach(el => { if (copy[el.dataset.label]) el.textContent = copy[el.dataset.label]; });
  const token = location.pathname.split('/').filter(Boolean)[1] || '';
  const valid = /^[A-Za-z0-9_-]{43}$/.test(token);
  const value = (fields, key) => fields?.[key]?.stringValue ?? fields?.[key]?.integerValue ?? '';
  const fail = () => { document.querySelector('#loading').classList.add('hidden'); const e=document.querySelector('#error'); e.textContent=copy.missing; e.classList.remove('hidden'); };
  if (!valid) return fail();
  const endpoint = `https://firestore.googleapis.com/v1/projects/ordernest-7e2ee/databases/(default)/documents/publicTracking/${encodeURIComponent(token)}`;
  fetch(endpoint, {headers:{Accept:'application/json'}}).then(r => { if(!r.ok) throw new Error(); return r.json(); }).then(doc => {
    const f=doc.fields||{}, status=value(f,'status'), due=Number(value(f,'dueAt')), updated=Number(value(f,'updatedAt'));
    const labels={Pending:copy.pending,Confirmed:copy.confirmed,InProgress:copy.progress,Ready:copy.ready,Completed:copy.completed,Cancelled:copy.cancelled};
    document.querySelector('#business').textContent=value(f,'businessName')||'OrderNest';
    document.querySelector('#title').textContent=value(f,'orderTitle');
    const pill=document.querySelector('#status-pill'); pill.textContent=labels[status]||copy.pending;
    if(status==='Cancelled') pill.classList.add('cancelled');
    const stage={Pending:0,Confirmed:0,InProgress:1,Ready:2,Completed:3}[status] ?? -1;
    document.querySelectorAll('.step').forEach((el,i)=>el.classList.toggle('done',i<=stage));
    if(due>0){document.querySelector('#due-row').classList.remove('hidden');document.querySelector('#due').textContent=new Intl.DateTimeFormat(ar?'ar-EG':'en',{dateStyle:'long'}).format(new Date(due));}
    document.querySelector('#updated').textContent=updated>0?new Intl.DateTimeFormat(ar?'ar-EG':'en',{dateStyle:'medium',timeStyle:'short'}).format(new Date(updated)):'—';
    document.querySelector('#loading').classList.add('hidden'); document.querySelector('#tracking').classList.remove('hidden');
  }).catch(fail);
})();
