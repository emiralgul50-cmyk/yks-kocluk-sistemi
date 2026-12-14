const menuToggle = document.querySelector('.mobile-menu-toggle');
menuToggle?.addEventListener('click', () => {
    const open = document.body.classList.toggle('mobile-menu-open');
    menuToggle.setAttribute('aria-expanded', String(open));
});

const reveal = document.querySelector('#reveal');
reveal?.addEventListener('click', () => {
    const field = document.querySelector('#password');
    const show = field.type === 'password';
    field.type = show ? 'text' : 'password';
    reveal.setAttribute('aria-pressed', show);
    reveal.setAttribute('aria-label', show ? 'Şifreyi gizle' : 'Şifreyi göster');
});

document.querySelector('#search')?.addEventListener('input', event => {
    const normalize = value => value.toLocaleLowerCase('tr').replaceAll('ı', 'i');
    const query = normalize(event.target.value.trim());
    let count = 0;
    document.querySelectorAll('.roster tbody tr').forEach(row => {
        const track=document.querySelector('#track').value;
        row.hidden = (track && track!==row.dataset.track) || !normalize(row.innerText || row.textContent).includes(query);
        if (!row.hidden) count++;
    });
    document.querySelector('#count').textContent = count;
    document.querySelector('#no-results').hidden = count > 0;
});

const data = document.querySelector('#net-data');
if (data) {
    const scores = JSON.parse(data.textContent);
    const select = document.querySelector('#series');
    const groups = new Map(scores.map(s => [String(s.OgrenciID), s.Ad]));
    if (select) {
        for (const [id, name] of groups) select.add(new Option(name, id));
        select.addEventListener('change', render);
    }
    function render() {
        const selected = scores.filter(s => !select || String(s.OgrenciID) === select.value);
        document.querySelector('#scoreCount').textContent=' · '+selected.length+' sonuç';
        const rows=selected.slice(-5);
        if(select){
          const a=document.querySelector('#scoreCount').previousElementSibling;
          const link=new URL(a.href);link.searchParams.set('student',select.value);a.href=link;
        }
        const panel = document.querySelector('#chart');
        const values = rows.map(s => Number(s.Net));
        const low = Math.floor(Math.min(0, ...values) / 10) * 10;
        const high = Math.max(10, Math.ceil(Math.max(...values) / 10) * 10);
        const fmt = n => n.toLocaleString('tr-TR', {maximumFractionDigits: 2});
        const x = i => rows.length === 1 ? 225 : 44 + i * 355 / (rows.length - 1);
        const y = n => 126 - 100 * (n - low) / (high - low);
        const points = values.map((v, i) => x(i) + ',' + y(v)).join(' ');
        const ns = 'http://www.w3.org/2000/svg';
        const svg = document.createElementNS(ns, 'svg');
        svg.setAttribute('viewBox', '0 0 445 155');
        svg.setAttribute('role','img');
        svg.setAttribute('aria-label', rows.map(s => s.DenemeAdi + ': ' + fmt(s.Net)).join(', '));
        function draw(tag, attrs, label, parent = svg) {
            const node = document.createElementNS(ns, tag);
            for (const [k,v] of Object.entries(attrs)) node.setAttribute(k,v);
            if (label != null) node.textContent = label;
            parent.append(node);
            return node;
        }
        const grad = draw('linearGradient',{id:'wash',x1:0,x2:0,y1:0,y2:1},null,draw('defs',{}));
        draw('stop',{offset:'0%','stop-color':'var(--green-400)','stop-opacity':.65},null,grad);
        draw('stop',{offset:'100%','stop-color':'var(--green-200)','stop-opacity':.07},null,grad);
        for (let i = 0; i <= 2; i++) {
            const tick = low + (high - low) * i / 2;
            draw('line',{x1:34,x2:423,y1:y(tick),y2:y(tick),stroke:'var(--border)'});
            draw('text',{x:12,y:y(tick)+4},fmt(tick));
        }
        if (rows.length > 1) {
            draw('polygon',{points:'44,126 ' + points + ' 399,126',fill:'url(#wash)'});
            draw('polyline',{points,stroke:'var(--green-800)','stroke-width':2.5,fill:'none'});
        }
        rows.forEach((r,i) => {
            draw('circle',{cx:x(i),cy:y(values[i]),r:4,stroke:'var(--green-800)','stroke-width':2,fill:'white'});
            draw('text',{x:x(i),y:y(values[i])-10,class:'point'},fmt(values[i]));
            draw('text',{x:x(i),y:148},r.Gun);
        });
        const summary = document.createElement('div');
        summary.className = 'latest';
        for (const [tag, text] of [['span','Son net'],['strong',fmt(values.at(-1))],['small',rows.at(-1).DenemeAdi]]) {
            const line = document.createElement(tag);
            line.textContent = text;
            summary.append(line);
        }
        panel.replaceChildren(svg, summary);
    }
    render();
}

{
 const bell=document.querySelector('#bell');
 if(bell){
  const box=bell.querySelector('#inbox');
  const url=bell.dataset.url;
  const node=(tag,text)=>{const elem=document.createElement(tag);elem.textContent=text;return elem};
  function mark(id,label){
    const btn=node('button',label);
    btn.onclick=async()=>{
      try{
        const csrf=document.querySelector('form[action$="/logout"] input[name="_csrf"]');
        const res=await fetch(url+'/'+id,{method:'POST',body:new URLSearchParams({_csrf:csrf.value})});
        if(!res.ok||res.redirected)throw Error();
        await load();
      }catch{box.textContent='İşlem başarısız. Sayfayı yenileyin.'}
    };
    return btn;
  }
  async function load(){
    try{
     const data=await (await fetch(url,{cache:'no-store'})).json();
     bell.querySelector('b').textContent=data.available?data.unread:'';
     box.replaceChildren();
     if(!data.items.length)box.textContent=data.available?'Bildirim yok.':'Bildirimler için veritabanı güncellemesi bekleniyor.';
     if(data.unread)box.append(mark(0,'Tümünü okundu işaretle'));
     for(const n of data.items){
      const el=node('article',''),link=node('a',n.title);
      el.classList.toggle('fresh',!n.read);
      if(n.link.startsWith('/denemeler?'))link.textContent='Denemeyi incele';
      if(n.link.startsWith('/tasks?')&&n.link.includes('&plan=')){
        link.textContent='Programı incele';n.link=n.link.replace('/tasks?', '/study-plans?');
      }
      if(/^\/(tasks|study-plans|meetings|denemeler)\?/.test(n.link))link.href=url.slice(0,url.lastIndexOf('/'))+n.link;
      el.append(node('strong',n.title),node('p',n.detail),link,node('br',''),node('small',n.date+' · '),n.read?node('span','Okundu'):mark(n.id,'Okundu işaretle'));
      box.append(el);
     }
    }catch{box.textContent='Bildirimlere erişilemiyor.'}
  }
  bell.ontoggle=()=>{if(bell.open)load()};
  load();setInterval(()=>{if(!document.hidden&&!bell.open)load()},60000);
 }
}

document.querySelector('#track')?.addEventListener('change',()=>document.querySelector('#search').dispatchEvent(new Event('input')));
document.querySelectorAll('.roster tbody tr').forEach(row=>row.onclick=e=>{if(!e.target.closest('a'))row.querySelector('a').click()});
