document.querySelectorAll('form[data-confirm]').forEach(form => {
    form.addEventListener('submit', event => {
        if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
});

const payload = document.getElementById('exam-data');
if (payload && typeof Chart !== 'undefined') {
    const { labels, totals, courses } = JSON.parse(payload.textContent);
    labels.forEach((text,i)=>{labels[i]=new Date(text.slice(0,10)+'T12:00').toLocaleDateString('tr-TR',{day:'numeric',month:'short',year:'numeric'})+text.slice(10)});
    const build = (canvas, label, data, color, limit) => new Chart(canvas, {
        type: 'line',
        data: { labels, datasets: [{ label, data, borderColor: color, fill:true, backgroundColor:({chart})=>{
            const g=chart.ctx.createLinearGradient(0,0,0,260);
            g.addColorStop(0,'#65ad8380'); g.addColorStop(1,'#e6f3eb10'); return g;
        }, tension: 0.2 }] },
        options: {
            locale: 'tr-TR',
            maintainAspectRatio: false,
            scales: { y: { suggestedMin:0, suggestedMax:canvas.id==='exam-net'?(canvas.dataset.type==='TYT'?120:80):limit, title: { display: true, text: 'Net' } },
                x: { ticks: { maxTicksLimit: 7, callback: function (index) {
                    return this.getLabelForValue(index).split(' · ')[0];
                } } } }
        }
    });
    build(document.getElementById('exam-net'), 'Toplam net', totals, '#146957');
    const selector = document.getElementById('exam-subject');
    courses.forEach(({ name }, index) => selector.add(new Option(name, index)));
    if (courses.length) {
        const chart = build(document.getElementById('exam-course-net'), courses[0].name, courses[0].nets, '#367c59',courses[0].limit);
        selector.addEventListener('change', () => {
            const { name, nets, limit } = courses[Number(selector.value)];
            Object.assign(chart.data.datasets[0], { label: name, data: nets });
            chart.options.scales.y.suggestedMax=limit;chart.update();
        });
    } else {
        selector.disabled = true;
    }
}

{
 const fmt=n=>n.toLocaleString('tr-TR',{minimumFractionDigits:2,maximumFractionDigits:2});
 if(payload){
   const v=JSON.parse(payload.textContent).totals.filter(x=>x!=null).map(Number);
   if(v.length){
    document.querySelector('#last-net').textContent=fmt(v.at(-1));
    document.querySelector('#best-net').textContent=fmt(Math.max(...v));
    if(v.length>1){
      const diff=v.at(-1)-v.at(-2), out=document.querySelector('#diff-net');
      out.textContent=(diff>0?'+':'')+fmt(diff);
      out.style.color=diff>0?'#286149':diff<0?'#ad2e35':'#53625a';
    }
   }
 }
 document.querySelector('.exam-student-filter select')?.addEventListener('change',e=>e.target.form.requestSubmit());
 const form=document.querySelector('#exam-form');
 if(form){
  function compute(){
   let sum=0;
   for(const row of form.querySelectorAll('fieldset')){
    const [c,w,b]=row.querySelectorAll('input[type=number]');
    const used=c.value!==''||w.value!=='';
    c.required=w.required=used;
    const left=Number(c.max)-Number(c.value)-Number(w.value);
    w.setCustomValidity(left<0?'Soru sınırı aşıldı':'');
    b.value=used&&left>=0?left:'';
    const net=Number(c.value)-w.value/4;
    row.querySelector('output').textContent=used&&left>=0?fmt(net)+' net':'Net —';
    if(left>=0)sum+=net;
   }
   document.querySelector('#exam-total').textContent='Toplam net '+fmt(sum);
  }
  form.addEventListener('input',compute); compute();
 }
}

{
 const bar=document.querySelector('#catalogBar');
 if(bar){
  const rows=[...document.querySelectorAll('tr[data-kind]')];
  const track=bar.querySelector('select'), query=bar.querySelector('input');
  const args=new URLSearchParams(location.search);
  let kind=bar.dataset.current||'TYT';
  track.value=args.get('track')||'';
  query.value=args.get('q')||'';
  const fold=value=>value.trim().toLocaleLowerCase('tr').replaceAll('ı','i');
  function filter(){
   const q=fold(query.value);
   for(const row of rows){
    const d=row.dataset, a=row.querySelector('a');
    row.hidden=d.kind!==kind || (!!track.value && !(d.fields||'').split(' ').includes(track.value)) ||
        !fold(a.textContent+' '+(d.topics||'')).includes(q);
    const url=new URL(a.href);
    url.searchParams.set('track',track.value);
    url.searchParams.set('q',query.value);
    a.href=url;
   }
   document.querySelector('#courseCount').textContent=rows.filter(r=>!r.hidden).length+' ders';
   const detail=document.querySelector('#ders');
   if(detail)detail.hidden=!rows.some(r=>r.classList.contains('selected')&&!r.hidden);
   for(const b of bar.querySelectorAll('button'))b.setAttribute('aria-pressed',String(b.dataset.kind===kind));
   for(const row of document.querySelectorAll('.exam-topic'))row.hidden=!fold(row.querySelector('[name=name]').value).includes(q)&&!fold(detail.querySelector('h2').textContent).includes(q);
  }
  query.oninput=track.onchange=filter;
  for(const row of rows)row.onclick=e=>{if(!e.target.closest('a'))row.querySelector('a').click()};
  bar.onclick=e=>{if(e.target.dataset.kind){kind=e.target.dataset.kind;filter()}};
  filter();
 }
}
