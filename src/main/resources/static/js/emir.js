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

  const meetings = all(".meeting");
  const period = one("#period");
  if (period) {
    period.onchange = () => {
      meetings.forEach(row => row.hidden = !row.dataset.period.includes(period.value));
      one("#noMeetings").hidden = meetings.some(row => !row.hidden);
    };
    all(".agenda a").forEach(link => link.onclick = () => {
      period.value = "";
      period.onchange();
    });
    const theme = getComputedStyle(document.documentElement);
    if (window.FullCalendar) {
      new FullCalendar.Calendar(one("#calendar"), {
        locale: "tr", firstDay: 1, height: 505, displayEventTime: true,
        initialView: innerWidth < 640 ? "listWeek" : "dayGridMonth",
        headerToolbar: {left:"prev,next", center:"title", right:"dayGridMonth,listWeek"},
        events: meetings.map(row => ({
          id: row.id, start: row.dataset.start, end: row.dataset.end,
          title: row.querySelector("strong").textContent + " · " + row.dataset.state,
          color: row.dataset.state === "İptal" ? theme.getPropertyValue("--text-secondary").trim() :
            row.dataset.type === "Sesli" ? theme.getPropertyValue("--green-900").trim() : theme.getPropertyValue("--green-800").trim()
        })),
        eventClick({event}) {
          period.value = "";
          period.onchange();
          document.getElementById(event.id).scrollIntoView({block:"center"});
        }
      }).render();
    } else {
      one("#calendar").textContent = "Takvim yüklenemedi. Görüşmeleri aşağıdaki listeden inceleyebilirsiniz.";
    }
  }

  const week = one("#weekFilter");
  if (week) {
    const requested = new URLSearchParams(location.search).get("plan");
    if (requested) week.value = requested;
    const day = one("#day"), state = one("#state"), tasks = all(".task");
    function filter() {
      tasks.forEach(row => {
        const t = row.dataset;
        row.hidden = !!((week.value && week.value !== t.plan) ||
          (day.value && day.value !== t.day) || (state.value && state.value !== t.done));
      });
      const visible = tasks.filter(row => !row.hidden);
      const completed = visible.filter(row => row.dataset.done === "true").length;
      const percent = visible.length ? Math.round(100 * completed / visible.length) : 0;
      one("#progress").value = percent;
      one("#ratio").textContent = completed + " / " + visible.length + " tamamlandı · %" + percent;
      one("#noTasks").hidden = visible.length > 0;
    }
    week.onchange = day.onchange = state.onchange = filter;
    all("button[data-day]").forEach(btn => btn.onclick = () => {
      day.value = btn.dataset.day;
      week.value = "";
      filter();
    });
    filter();
  }

  const editor = one("#meetingForm, #taskForm");
  if (!editor) return;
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
});
