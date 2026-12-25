const TOP = 92, BOTTOM = 26, RIGHT = 52, SLIDE_MS = 600;
const find = id => document.getElementById(id);
const css = name => getComputedStyle(document.documentElement).getPropertyValue(name);
const colours = { mint: css('--mint'), rose: css('--rose'), hairline: css('--hairline'), dim: css('--dim') };
let shown, selected, slideFrom = 0;

/** Asks Java for something. The answer is always a new snapshot. */
function ask(request) {
  window.cefQuery({ request, onSuccess: answer => show(JSON.parse(answer)), onFailure: (code, text) => console.error(text) });
}

function show(snapshot) {
  const before = selected;
  shown = snapshot;
  selected = snapshot.rows.find(process => process.pid === snapshot.selected);
  find('status').textContent = snapshot.status;
  find('processes').replaceChildren(...snapshot.rows.map(row));
  if (!selected) {
    return;
  }
  find('name').textContent = selected.name;
  find('details').textContent = selected.details;
  find('used').textContent = `${selected.memory} MB`;
  find('heap').textContent = `of a ${selected.heap} MB heap`;
  find('heap').style.left = `${find('used').offsetWidth + 14}px`;
  find('cpu').textContent = `${selected.cpu.toFixed(1)} %`;
  find('threads').textContent = selected.threads;
  find('pause').textContent = `${selected.pause.toFixed(1)} ms`;
  selected.regions.forEach((kind, i) => find('map').children[i].className = kind);
  for (const kind of find('legend').children) {
    kind.lastChild.textContent = selected.regions.filter(region => region === kind.className).length;
  }
  const newSample = before?.pid === selected.pid && String(before.history) !== String(selected.history);
  slideFrom = newSample ? performance.now() : -SLIDE_MS;
  requestAnimationFrame(draw);
}

function row(process) {
  const line = document.createElement('li');
  const points = process.history.map((memory, i) => `${i * 60 / (process.history.length - 1)},${20 * (1 - memory / process.ceiling)}`);
  line.innerHTML = `<div><span class="title">${process.name}</span><small>${process.pid}, ${process.threads} threads</small></div>
    <svg width="60" height="20" overflow="visible"><polyline points="${points.join(' ')}"/></svg><b>${process.memory}</b>`;
  line.classList.toggle('selected', process.pid === shown.selected);
  line.onmousedown = () => ask(`select ${process.pid}`);
  return line;
}

/** The memory of the last minute, with a mark where the garbage collector ran. */
function draw(now) {
  const canvas = find('chart');
  const { clientWidth: width, clientHeight: height } = canvas;
  canvas.width = width * devicePixelRatio;
  canvas.height = height * devicePixelRatio;
  const g = canvas.getContext('2d');
  g.scale(devicePixelRatio, devicePixelRatio);
  const { history, ceiling } = selected;
  const right = width - 10, plot = right - RIGHT, floor = height - BOTTOM, step = plot / (history.length - 1);
  const y = memory => TOP + (floor - TOP) * (1 - memory / ceiling);
  const elapsed = Math.min(1, Math.max(0, now - slideFrom) / SLIDE_MS);
  const slide = (1 - elapsed) ** 3 * step;

  g.lineWidth = 1;
  for (const value of [0, ceiling / 2, ceiling]) {
    const at = Math.floor(y(value)) + 0.5;
    g.strokeStyle = `${colours.hairline}8c`;
    g.beginPath(); g.moveTo(0, at); g.lineTo(plot, at); g.stroke();
    write(g, '11px Mono', colours.dim, 'right', value, right, at + 4);
  }
  write(g, '12px Regular', colours.dim, 'left', '60 seconds ago', 0, height - 4);
  write(g, '12px Regular', colours.dim, 'right', 'now', plot, height - 4);

  g.save();
  g.beginPath(); g.rect(0, 0, plot, height); g.clip();
  const line = new Path2D();
  line.moveTo(slide - step, y(history[0]));
  history.forEach((memory, i) => line.lineTo(i * step + slide, y(memory)));
  const area = new Path2D(line);
  area.lineTo(plot + slide, floor); area.lineTo(slide - step, floor);
  const gradient = g.createLinearGradient(0, TOP, 0, floor);
  gradient.addColorStop(0, `${colours.mint}61`); gradient.addColorStop(1, `${colours.mint}05`);
  g.fillStyle = gradient; g.fill(area);
  g.strokeStyle = colours.mint; g.lineWidth = 2.5; g.lineCap = g.lineJoin = 'round'; g.stroke(line);
  history.forEach((memory, i) => {
    const freed = i > 0 ? history[i - 1] - memory : 0;
    if (freed > 0) {
      dot(g, colours.rose, i * step + slide, y(memory), 3.5);
      write(g, '11px Mono', colours.rose, 'left', `-${freed}`, i * step + slide - 8, y(memory) + 18);
    }
  });
  g.restore();
  dot(g, `${colours.mint}40`, plot, y(history.at(-1)), 9);
  dot(g, colours.mint, plot, y(history.at(-1)), 4.5);
  if (elapsed < 1) {
    requestAnimationFrame(draw);
  }
}

function write(g, font, colour, side, text, x, y) {
  g.font = font; g.fillStyle = colour; g.textAlign = side;
  g.fillText(text, x, y);
}

function dot(g, colour, x, y, radius) {
  g.fillStyle = colour;
  g.beginPath(); g.arc(x, y, radius, 0, Math.PI * 2); g.fill();
}

find('map').innerHTML = Array.from({ length: 288 }, (_, i) => `<i style="--column:${i % 36}"></i>`).join('');
find('legend').innerHTML = [['EDEN', 'Eden'], ['SURVIVOR', 'Survivor'], ['OLD', 'Old'], ['FREE', 'Free']]
  .map(([kind, title]) => `<li class="${kind}">${title}<b></b></li>`).join('');
find('search').oninput = event => ask(`search ${event.target.value}`);
find('collect').onclick = () => ask('collect');
document.fonts.load('11px Mono').then(() => {
  ask('snapshot');
  setInterval(() => ask('refresh'), 1000);
  requestAnimationFrame(() => requestAnimationFrame(() => ask('painted')));
});
