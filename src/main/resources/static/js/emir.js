document.addEventListener("DOMContentLoaded", () => {
  const one = selector => document.querySelector(selector);
  const all = selector => [...document.querySelectorAll(selector)];
  one("#back")?.addEventListener("click", () => history.back());
  const chat = one("#history");
  if (chat) chat.scrollTop = chat.scrollHeight;
  all(".confirm").forEach(form => form.onsubmit = () => confirm("Görev silinsin mi?"));

  all('input[type=date][name=start]').forEach(start => start.onchange = () => {
    if (start.value) start.form.elements.end.valueAsNumber = start.valueAsNumber + 6*86400000;
  });

  all('button[value=cancel]').forEach(b=>b.onclick=()=>confirm('Görüşme iptal edilsin mi?'));
  const meetings = all(".meeting");
  const period = one("#period");
  if (period) {
    one('.intro select[name=student]')?.addEventListener('change',e=>e.target.form.requestSubmit());
    period.onchange = () => {
      meetings.forEach(row => row.hidden = !row.dataset.period.includes(period.value));
      one("#noMeetings").hidden = meetings.some(row => !row.hidden);
    };
    all(".agenda a").forEach(link => link.onclick = () => {
      period.value = "";
      period.onchange();
    });
    if (window.FullCalendar) {
      const colors={'Planlandı':'#2865a0','İptal':'#ac3030','Süresi Geçti':'#a45100','Tamamlandı':'#367c59'};
      const calendar=new FullCalendar.Calendar(one("#calendar"), {
        locale:'tr',firstDay:1,height:'auto',displayEventTime:true,
        allDaySlot:false,nowIndicator:true,eventMinHeight:26,
        slotMinTime:'08:00:00',slotMaxTime:'23:00:00',
        slotLabelFormat:{hour:'2-digit',minute:'2-digit',hour12:false},
        eventTimeFormat:{hour:'2-digit',minute:'2-digit',hour12:false},
        initialView:innerWidth<640?'listWeek':'dayGridMonth',
        headerToolbar:{left:'prev,next today',center:'title',right:'dayGridMonth,timeGridWeek,listWeek'},
        events(info,success){
          const shared=one('#allMeetings')?.checked;
          success((shared?all('.calendarData'):meetings).map(row=>({
            id:row.dataset.id,extendedProps:{shared:Boolean(shared)},start:row.dataset.start,end:row.dataset.end,
            title:(row.dataset.title||row.querySelector('strong').textContent)+' · '+row.dataset.state,
            color:colors[row.dataset.state]
          })));
        },
        dateClick(info){
          const editor=one('#meetingForm');
          if(!editor)return;
          const f=editor.querySelector('form');
          f.reset(); editor.open=true;
          const start=info.dateStr.slice(0,10)+'T'+(info.allDay?'15:00':info.dateStr.slice(11,16));
          f.elements.start.value=start;
          f.elements.end.value=new Date(Date.parse(start+'Z')+1800000).toISOString().slice(0,16);
          editor.scrollIntoView({block:'center'});
        },
        eventClick({event}){
          const row=(event.extendedProps.shared?all('.calendarData'):meetings).find(r=>r.dataset.id===event.id);
          if(!row)return;
          const d=row.dataset, planned=['Planlandı','Süresi Geçti'].includes(d.state);
          const fmt=s=>new Date(s).toLocaleString('tr-TR',{dateStyle:'medium',timeStyle:'short'});
          one('#meetingTitle').textContent=[d.name,d.type==='Sesli'?'Sesli':'Görüntülü',d.state].join(' · ');
          one('#meetingWhen').textContent=fmt(d.start)+' – '+fmt(d.end);
          one('#meetingNote').textContent=d.note||row.querySelector('.text')?.textContent||'Görüşme notu yok.';
          const join=one('#joinCall');
          join.hidden=!d.link||!planned;
          if(!join.hidden)join.href=d.link;else join.removeAttribute('href');
          const actions=one('#meetingActions');
          if(actions){
            actions.hidden=!planned;
            actions.elements.student.value=d.student;
            actions.elements.id.value=d.id;
            one('#editCall').href='?'+new URLSearchParams({student:d.student,edit:d.id});
          }
          one('#meetingInfo').showModal();
        }
      });
      calendar.render();
      one('#fullHours').onchange=e=>calendar.batchRendering(()=>{
        calendar.setOption('slotMinTime',e.target.checked?'00:00:00':'08:00:00');
        calendar.setOption('slotMaxTime',e.target.checked?'24:00:00':'23:00:00');
      });
      if([...meetings,...all('.calendarData')].some(r=>r.dataset.start.slice(11,16)<'08:00'||r.dataset.end.slice(11,16)>'23:00'||r.dataset.start.slice(0,10)!==r.dataset.end.slice(0,10))) {
        one('#fullHours').checked=true;
        one('#fullHours').dispatchEvent(new Event('change'));
      }
      one('#allMeetings')?.addEventListener('change',()=>calendar.refetchEvents());
    } else {
      one("#calendar").textContent = "Takvim yüklenemedi. Görüşmeleri aşağıdaki listeden inceleyebilirsiniz.";
    }
  }

  const clone=one('#cloneWeek');
  if(clone){
    const f=clone.elements, original=f.title.value.trim();
    let automatic=true;
    function suggest(){
      if(!automatic||!f.start.value||!f.end.value)return;
      f.title.value=weekTitle(original,f.start.value,f.end.value);
    }
    f.title.oninput=()=>automatic=false;
    clone.addEventListener('change',suggest);
    suggest();
  }
  for(const more of all('.more')){
    const dialog=more.nextElementSibling, form=dialog.querySelector('.transfer');
    const picker=form.querySelector('.destinations'), modes=[...form.querySelectorAll('[name=mode]')];
    const boxes=[...picker.querySelectorAll('input')];
    more.onclick=()=>{
      picker.hidden=true;
      boxes.forEach(x=>{x.checked=false;x.required=false});
      modes.forEach(b=>{b.hidden=false;b.textContent=b.dataset.caption||b.textContent});
      dialog.showModal();
    };
    for(const b of modes){
      b.dataset.caption=b.textContent;
      if(['daily','weekday'].includes(b.value))continue;
      b.onclick=e=>{
        if(!picker.hidden){
          if(!boxes.some(x=>x.checked)){e.preventDefault();boxes[0].focus()}
          return;
        }
        e.preventDefault();
        picker.hidden=false;
        boxes.forEach(x=>x.type=b.value==='spread'?'checkbox':'radio');
        modes.forEach(x=>x.hidden=x!==b);
        b.textContent=b.dataset.caption+' · Onayla';
        boxes[0].focus();
      };
    }
  }

  const week = one("#weekFilter");
  if (week) {
    const requested = new URLSearchParams(location.search).get("plan");
    if (requested) week.value = requested;
    const day = one("#day"), state = one("#state"), tasks = all(".task");
    let current=!requested;
    const {today,monday,sunday}=week.dataset;
    const course=one('#courseFilter'), unit=one('#unitFilter');
    one('#thisWeek').onclick=()=>{current=true;week.value=day.value='';filter()};
    const boxes=all('.task input[name=ids]');
    function selection(){
      const btn=one('#removeSelected');
      if(!btn)return;
      const n=boxes.filter(b=>b.checked).length;
      btn.disabled=!n||n>100;
      btn.textContent='Seçilenleri sil ('+n+'/100)';
    }
    boxes.forEach(b=>b.onchange=selection);
    for(const b of all('#selectVisible,#clearVisible'))b.onclick=()=>{
      boxes.forEach(x=>x.checked=b.id==='selectVisible'&&!x.closest('.task').hidden);
      selection();
    };
    one('#bulk')?.addEventListener('submit',e=>{
      const count=all('.task input:checked').length;
      if(!count || !confirm(count+' görev silinsin mi?')) e.preventDefault();
    });
    tasks.filter(r=>r.dataset.day===today).reverse().forEach(r=>one('.task').before(r));
    function filter() {
      tasks.forEach(row => {
        const t = row.dataset;
        const late=t.done==='false'&&t.day<today;
        if(late){row.querySelector('strong').textContent='Gecikti';row.classList.add('late')}
        row.hidden = !!((current&&(t.day<monday||t.day>sunday)) ||
          (course.value && t.course!==course.value) ||
          !t.unit.toLocaleLowerCase('tr').includes(unit.value.trim().toLocaleLowerCase('tr')) ||
          (week.value && week.value !== t.plan) ||
          (day.value && day.value !== t.day) || (state.value==='late'?!late:state.value && state.value !== t.done));
        const box=row.querySelector('[name=ids]');
        if(box&&row.hidden) box.checked=false;
      });
      const visible = tasks.filter(row => !row.hidden);
      selection();
      all('.taskDay').forEach(el=>el.remove());
      const seen=new Set();
      for(const row of all('.task:not([hidden])')){
        if(seen.has(row.dataset.day))continue;
        seen.add(row.dataset.day);
        const group=document.createElement('h3');
        group.className='taskDay';
        group.textContent=new Date(row.dataset.day+'T12:00').toLocaleDateString('tr-TR',{weekday:'long',day:'numeric',month:'long'});
        row.before(group);
      }
      for(const btn of all('button[data-day]'))btn.setAttribute('aria-pressed',String(!current&&!week.value&&day.value===btn.dataset.day));
      for(const el of [week,day,course,unit,state])el.classList.toggle('activeFilter',Boolean(el.value));
      const completed = visible.filter(row => row.dataset.done === "true").length;
      const percent = visible.length ? Math.round(100 * completed / visible.length) : 0;
      one("#progress").value = percent;
      one("#ratio").textContent = completed + " / " + visible.length + " tamamlandı · %" + percent;
      for(const [key,label] of [['questions',' soru'],['minutes',' dk']])
        one('#'+key).textContent=visible.reduce((s,r)=>s+Number(r.dataset[key]),0)+label;
      one('#thisWeek').setAttribute('aria-pressed',String(current));
      one("#noTasks").hidden = visible.length > 0;
    }
    week.onchange=day.onchange=()=>{current=false;filter()};
    course.onchange=unit.oninput=state.onchange=filter;
    all("button[data-day]").forEach(btn => btn.onclick = () => {
      current=false;day.value = btn.dataset.day;
      week.value = "";
      filter();
    });
    filter();
  }

  let source;
  all('.week article[draggable=true]').forEach(card=>{
    card.ondragstart=e=>{if(card.querySelector('dialog[open]')){e.preventDefault();return}source=card;e.dataTransfer.setData('text/plain','task');e.dataTransfer.effectAllowed='copyMove'};
    card.ondragend=()=>{source=null;all('.drop').forEach(x=>x.classList.remove('drop'))};
  });
  all('[data-dest]').forEach(col=>{
    col.ondragover=e=>{
      if(!source)return;
      e.preventDefault();
      e.dataTransfer.dropEffect=e.ctrlKey?'copy':'move';
      col.classList.add('drop');
      one('#dragHint').textContent=(e.ctrlKey?'Kopyala → ':'Taşı → ')+col.dataset.dest;
    };
    col.ondragleave=e=>{if(!col.contains(e.relatedTarget))col.classList.remove('drop')};
    col.ondrop=e=>{
      if(!source)return;
      e.preventDefault();
      const f=source.querySelector('.transfer');
      f.querySelectorAll('[name=days]').forEach(x=>x.checked=x.value===col.dataset.dest);
      f.requestSubmit(f.querySelector(e.ctrlKey?'[value=copy]':'[value=move]'));
    };
  });

  const editor = one("#meetingForm, #taskForm");
  if (!editor) return;
  if(new URLSearchParams(location.search).has('new'))editor.open=true;
  const form = editor.querySelector("form"), fields = form.elements;
  function sync() {
    if (fields.type) {
      fields.link.disabled = fields.type.value === "Sesli";
      fields.link.required = !fields.link.disabled;
      return;
    }
    const plan = fields.plan.selectedOptions[0];
    // Editing keeps the original program, as required by the scoped UPDATE.
    for (const option of fields.plan.options)
      option.disabled = !!fields.id.value && option !== plan;
    fields.day.min = plan.dataset.start;
    fields.day.max = plan.dataset.end;
    if (!fields.day.value && !fields.day.validity.badInput) fields.day.value = plan.dataset.start;
    const options = [...fields.topic.options];
    for (const opt of options) opt.disabled = opt.hidden = opt.dataset.course !== fields.course.value;
    if (!fields.topic.selectedOptions[0] || fields.topic.selectedOptions[0].disabled)
      fields.topic.value = options.find(opt => !opt.disabled)?.value ?? "";
  }
  function init() {
    if (week?.value) fields.plan.value = week.value;
    sync();
  }
  init();
  form.onreset = () => queueMicrotask(() => {
    fields.id.value = "";
    init();
  });
  form.onchange = event => {
    if (event.target === fields.plan) fields.day.value = fields.plan.selectedOptions[0].dataset.start;
    if (event.target !== fields.day) sync();
  };
  all(".edit").forEach(btn => btn.onclick = () => {
    const row = btn.closest("section");
    for (const [key,value] of Object.entries(row.dataset)) {
      if (fields.namedItem(key)) fields.namedItem(key).value = value;
    }
    if (week) fields.title.value = row.querySelector("h2").textContent;
    else {
      fields.note.value = row.querySelector(".text").textContent;
      fields.link.value = row.dataset.link || "";
    }
    sync();
    editor.open = true;
    editor.scrollIntoView({block:"center"});
  });
  if(period){
    const id=new URLSearchParams(location.search).get('edit');
    meetings.find(r=>r.dataset.id===id)?.querySelector('.edit')?.click();
  }
  if(week){
    const params=new URLSearchParams(location.search);
    if(params.has('add')){editor.open=true;fields.day.value=params.get('add')}
    if(params.has('edit')) all('.task').find(r=>r.dataset.id===params.get('edit'))?.querySelector('.edit')?.click();
  }
});

function weekTitle(title,start,end){
  const a=new Date(start+'T12:00'), b=new Date(end+'T12:00');
  const month=d=>d.toLocaleString('tr-TR',{month:'long'});
  const sameYear=a.getFullYear()===b.getFullYear();
  let first=String(a.getDate());
  if(a.getMonth()!==b.getMonth()||!sameYear)first+=' '+month(a);
  if(!sameYear)first+=' '+a.getFullYear();
  const range=first+'–'+b.getDate()+' '+month(b);
  const m='(?:Ocak|Şubat|Mart|Nisan|Mayıs|Haziran|Temmuz|Ağustos|Eylül|Ekim|Kasım|Aralık)';
  const re=new RegExp('^[0-9]{1,2}(?: +'+m+'(?: +[0-9]{4})?)? *[-–—] *[0-9]{1,2} +'+m+'( +[0-9]{4})?(?= |$)','iu');
  return title.replace(re,(_,year)=>range+(!sameYear||year?' '+b.getFullYear():''));
}
