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
        row.hidden = !normalize(row.innerText || row.textContent).includes(query);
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
        const rows = scores.filter(s => !select || String(s.OgrenciID) === select.value).slice(-5);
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
