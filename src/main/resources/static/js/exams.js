const menuToggle = document.querySelector('.exam-menu-toggle');
menuToggle?.addEventListener('click', () => {
    const open = document.body.classList.toggle('exam-menu-open');
    menuToggle.setAttribute('aria-expanded', String(open));
});

document.querySelectorAll('form[data-confirm]').forEach(form => {
    form.addEventListener('submit', event => {
        if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
});

const payload = document.getElementById('exam-data');
if (payload && typeof Chart !== 'undefined') {
    const { labels, totals, courses } = JSON.parse(payload.textContent);
    const build = (canvas, label, data, color) => new Chart(canvas, {
        type: 'line',
        data: { labels, datasets: [{ label, data, borderColor: color, backgroundColor: color, tension: 0.2 }] },
        options: {
            locale: 'tr-TR',
            maintainAspectRatio: false,
            scales: { y: { title: { display: true, text: 'Net' } },
                x: { ticks: { maxTicksLimit: 7, callback: function (index) {
                    return this.getLabelForValue(index).split(' · ')[0];
                } } } }
        }
    });
    build(document.getElementById('exam-net'), 'Toplam net', totals, '#146957');
    const selector = document.getElementById('exam-subject');
    courses.forEach(({ name }, index) => selector.add(new Option(name, index)));
    if (courses.length) {
        const chart = build(document.getElementById('exam-course-net'), courses[0].name, courses[0].nets, '#3057a3');
        selector.addEventListener('change', () => {
            const { name, nets } = courses[Number(selector.value)];
            Object.assign(chart.data.datasets[0], { label: name, data: nets });
            chart.update();
        });
    } else {
        selector.disabled = true;
    }
}
