'use strict';

const PAGE_SIZE = 20;
const STATUSES = { NEW: 'New', ASSIGNED: 'Assigned', IN_PROGRESS: 'In progress', RESOLVED: 'Resolved', CLOSED: 'Closed' };
const CATEGORIES = { HARDWARE: 'Hardware', SOFTWARE: 'Software', NETWORK: 'Network', ACCOUNT: 'Account' };
const PRIORITIES = { LOW: 'Low', MEDIUM: 'Medium', HIGH: 'High' };
const ACTIVE = { ACTIVE: 'Active (assigned or in progress)' };
const ROLES = { REQUESTER: 'Requester', TECHNICIAN: 'Technician', SUPERVISOR: 'Supervisor' };

const view = document.getElementById('view');
const message = document.getElementById('message');
const userArea = document.getElementById('user');

let me = null;
let rules = null;
const START_LIST = { page: 0, status: '', mine: true, technicianId: '' };

let list = { ...START_LIST };
let drawing = 0;
let drafts = { owner: null, forms: {} };

class ApiError extends Error {
  constructor(status, detail) {
    super(detail);
    this.status = status;
  }
}

async function api(path, { method = 'GET', body, login } = {}) {
  const headers = { 'X-Requested-With': 'XMLHttpRequest' };
  if (body) headers['Content-Type'] = 'application/json';
  if (login) headers.Authorization = 'Basic ' + encodeLogin(login);
  let response;
  try {
    response = await fetch(path, { method, headers, body: body && JSON.stringify(body) });
  } catch {
    throw new ApiError(0, 'The server cannot be reached. Check your connection and try again.');
  }
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) {
    throw new ApiError(response.status, (data && data.detail) || 'The request failed (' + response.status + ').');
  }
  return { data, total: Number(response.headers.get('X-Total-Count')) };
}

function encodeLogin({ email, password }) {
  return btoa(String.fromCharCode(...new TextEncoder().encode(email + ':' + password)));
}

function el(tag, attributes = {}, ...children) {
  const element = document.createElement(tag);
  for (const [name, value] of Object.entries(attributes)) {
    if (name.startsWith('on')) element.addEventListener(name.slice(2), value);
    else if (value === true) element.setAttribute(name, '');
    else if (value !== false && value != null) element.setAttribute(name, value);
  }
  element.append(...children.flat(Infinity).filter(child => child != null && child !== false));
  return element;
}

function show(text, isError = false) {
  message.textContent = text;
  message.classList.toggle('error', isError);
  message.hidden = !text;
  if (text) message.scrollIntoView({ block: 'nearest' });
}

function field(label, control, hint) {
  return el('label', {}, label, hint && el('span', { class: 'hint' }, hint), control);
}

function select(name, options, selected, attributes = {}) {
  return el('select', { name, ...attributes }, Object.entries(options).map(([value, text]) =>
    el('option', { value, selected: value === selected }, text)));
}

function form(buttonText, submit, ...children) {
  const button = el('button', { type: 'submit' }, buttonText);
  return el('form', {
    onsubmit: async event => {
      event.preventDefault();
      button.disabled = true;
      try {
        await submit(Object.fromEntries(new FormData(event.target)));
      } catch (error) {
        handle(error);
      } finally {
        button.disabled = false;
      }
    }
  }, children, button);
}

function keepDraft(key, formElement) {
  for (const [name, value] of Object.entries(drafts.forms[key] || {})) {
    formElement.elements[name].value = value;
  }
  formElement.addEventListener('input', () => {
    drafts.forms[key] = Object.fromEntries(new FormData(formElement));
  });
  return formElement;
}

function handle(error) {
  if (error.status === 401 && me) {
    me = null;
    drawLogin();
    show('Your session has ended. Please log in again.', true);
    return;
  }
  show(error.message, true);
}

function date(value) {
  return new Date(value).toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' });
}

function tags(ticket) {
  return [
    el('span', { class: ticket.status === 'CLOSED' || ticket.status === 'RESOLVED' ? 'tag done' : 'tag' }, STATUSES[ticket.status]),
    ticket.escalated && el('span', { class: 'tag escalated' }, 'Escalated'),
    ticket.overdue && !ticket.escalated && el('span', { class: 'tag late' }, 'Overdue')
  ];
}

function drawUser() {
  userArea.replaceChildren(...(me ? [
    el('span', {}, me.name + ' (' + ROLES[me.role] + ')'),
    el('button', { type: 'button', class: 'plain', onclick: logout }, 'Log out')
  ] : []));
}

function drawLogin() {
  drawing++;
  drawUser();
  view.replaceChildren(el('section', { class: 'panel narrow' },
    el('h1', {}, 'Log in'),
    form('Log in', async login => {
      try {
        me = (await api('/api/me', { login })).data;
      } catch (error) {
        throw error.status === 401 ? new ApiError(401, 'The email or password is wrong.') : error;
      }
      list = { ...START_LIST };
      if (drafts.owner !== me.id) drafts = { owner: me.id, forms: {} };
      show('');
      await draw();
    },
      field('Email', el('input', { name: 'email', type: 'email', autocomplete: 'username', required: true })),
      field('Password', el('input', { name: 'password', type: 'password', autocomplete: 'current-password', required: true })))));
}

async function logout() {
  try {
    await api('/api/logout', { method: 'POST' });
  } catch (error) {
    if (error.status !== 401) return handle(error);
  }
  me = null;
  drafts = { owner: null, forms: {} };
  history.replaceState(null, '', '#/');
  show('');
  drawLogin();
}

async function draw() {
  if (!me) return drawLogin();
  const current = ++drawing;
  drawUser();
  const match = location.hash.match(/^#\/tickets\/(\d+)$/);
  try {
    rules ??= (await api('/api/rules')).data;
    const content = match ? await ticketPage(match[1]) : await homePage();
    if (current === drawing) view.replaceChildren(...content);
  } catch (error) {
    if (current !== drawing) return;
    if (match && error.status === 404) {
      view.replaceChildren(el('p', {}, el('a', { href: '#/' }, 'Back to the list')));
    }
    handle(error);
  }
}

async function homePage() {
  if (me.role === 'REQUESTER') {
    return [el('div', { class: 'columns' }, reportPanel(), await listPanel('My tickets'))];
  }
  if (me.role === 'SUPERVISOR') {
    const { data: technicians } = await api('/api/technicians');
    return [...await dashboard(technicians), await listPanel('Tickets', technicians)];
  }
  return [await listPanel(list.mine ? 'My tickets' : 'All tickets')];
}

function reportPanel() {
  return el('section', { class: 'panel' },
    el('h2', {}, 'Report a problem'),
    keepDraft('report', form('Send report', async body => {
      const ticket = (await api('/api/tickets', { method: 'POST', body })).data;
      delete drafts.forms.report;
      list.page = 0;
      list.status = '';
      await draw();
      show('Thank you. Your problem was reported as ticket #' + ticket.id + '.');
    },
      field('What is wrong?', el('input', { name: 'title', maxlength: 100, required: true }), 'A short title, for example: Printer does not print'),
      field('Details', el('textarea', { name: 'description', maxlength: 2000, required: true }), 'What happened? What did you try?'),
      field('Category', el('select', { name: 'category', required: true },
        el('option', { value: '' }, 'Please choose'),
        Object.entries(CATEGORIES).map(([value, text]) => el('option', { value }, text)))),
      field('Location', el('input', { name: 'location', maxlength: 50, required: true }), 'Building or room'))));
}

async function listPanel(title, technicians = []) {
  const query = new URLSearchParams({ page: list.page, size: PAGE_SIZE });
  if (list.status === 'ACTIVE') query.set('active', 'true');
  else if (list.status) query.set('status', list.status);
  if (list.technicianId) query.set('technicianId', list.technicianId);
  if (me.role === 'TECHNICIAN' && list.mine) query.set('mine', 'true');
  const { data: tickets, total } = await api('/api/tickets?' + query);
  const pages = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const showTechnician = me.role !== 'REQUESTER';
  const change = values => {
    list = { ...list, page: 0, ...values };
    show('');
    draw();
  };
  return el('section', { class: 'panel', id: 'tickets' },
    el('div', { class: 'row between' },
      el('h2', {}, title + ' (' + total + ')'),
      el('div', { class: 'row' },
        me.role === 'TECHNICIAN' && field('Show', select('mine', { true: 'Assigned to me', false: 'All tickets' },
          String(list.mine), { onchange: event => change({ mine: event.target.value === 'true' }) })),
        technicians.length > 0 && field('Technician', el('select', { name: 'technician', onchange: event => change({ technicianId: event.target.value }) },
          el('option', { value: '' }, 'All'),
          technicians.map(technician => el('option', { value: technician.id, selected: String(technician.id) === list.technicianId }, technician.name)))),
        field('Status', select('status', { '': 'All', ...ACTIVE, ...STATUSES }, list.status,
          { onchange: event => change({ status: event.target.value }) })))),
    tickets.length ? el('div', { class: 'scroll' }, el('table', {},
      el('thead', {}, el('tr', {}, ['No.', 'Problem', 'Status', 'Priority', showTechnician && 'Technician', 'Location', 'Reported'].filter(Boolean).map(text => el('th', { scope: 'col' }, text)))),
      el('tbody', {}, tickets.map(ticket => el('tr', {},
        el('td', { class: 'fixed' }, '#' + ticket.id),
        el('td', { class: 'title' }, el('a', { href: '#/tickets/' + ticket.id }, ticket.title)),
        el('td', {}, tags(ticket)),
        el('td', { class: 'fixed' }, PRIORITIES[ticket.priority] || 'Not set'),
        showTechnician && el('td', {}, ticket.technicianName || 'Nobody yet'),
        el('td', {}, ticket.location),
        el('td', { class: 'fixed' }, date(ticket.createdAt)))))))
      : el('p', { class: 'empty' }, 'There are no tickets here.'),
    pages > 1 && el('div', { class: 'row between' },
      el('button', { type: 'button', class: 'plain', disabled: list.page === 0, onclick: () => change({ page: list.page - 1 }) }, 'Newer'),
      el('span', { class: 'small' }, 'Page ' + (list.page + 1) + ' of ' + pages),
      el('button', { type: 'button', class: 'plain', disabled: list.page + 1 >= pages, onclick: () => change({ page: list.page + 1 }) }, 'Older')));
}

async function dashboard(technicians) {
  const { data: summary } = await api('/api/dashboard');
  const showWork = async technician => {
    list = { ...START_LIST, status: 'ACTIVE', technicianId: String(technician.id) };
    await draw();
    document.getElementById('tickets').scrollIntoView();
  };
  const number = (text, value, alarm) =>
    el('div', { class: alarm && value > 0 ? 'number alarm' : 'number' }, el('strong', {}, String(value)), text);
  return [
    el('h1', {}, 'Dashboard'),
    el('div', { class: 'numbers' },
      number('Open', summary.open),
      number('Not assigned', summary.unassigned),
      number('Overdue', summary.overdue),
      number('Escalated', summary.escalated, true)),
    summary.escalatedTicketIds.length > 0 && el('section', { class: 'panel' },
      el('h2', {}, 'Escalated tickets, oldest first'),
      el('div', { class: 'row' }, summary.escalatedTicketIds.map(id => el('a', { href: '#/tickets/' + id }, 'Ticket #' + id)))),
    el('section', { class: 'panel' },
      el('h2', {}, 'Technicians'),
      el('dl', {}, technicians.map(technician => [
        el('dt', {}, technician.name),
        el('dd', {}, technician.openTickets + ' of ' + rules.maxOpenTicketsPerTechnician + ' open tickets ',
          technician.openTickets > 0 && el('button', { type: 'button', class: 'link', onclick: () => showWork(technician) }, 'Show tickets'))])))
  ].filter(Boolean);
}

async function ticketPage(id) {
  const [{ data: ticket }, { data: changes }, { data: technicians }] = await Promise.all([
    api('/api/tickets/' + id),
    api('/api/tickets/' + id + '/history'),
    me.role === 'SUPERVISOR' ? api('/api/technicians') : { data: [] }
  ]);
  const person = (userId, name) => userId === me.id ? name + ' (you)' : name;
  const row = (name, value) => value != null && [el('dt', {}, name), el('dd', {}, value)];
  const actions = ticketActions(ticket, technicians);
  return [
    el('p', {}, el('a', { href: '#/' }, 'Back to the list')),
    el('h1', {}, '#' + ticket.id + ' ' + ticket.title),
    el('div', { class: 'columns' },
      el('section', { class: 'panel actions' },
        el('div', {}, el('h2', {}, 'What you can do'),
          actions.length ? null : el('p', { class: 'empty' }, waitingText(ticket))),
        actions),
      el('div', {},
        el('section', { class: 'panel' },
          el('p', {}, tags(ticket)),
          el('p', { class: 'text' }, ticket.description),
          el('dl', {},
            row('Category', CATEGORIES[ticket.category]),
            row('Location', ticket.location),
            row('Priority', PRIORITIES[ticket.priority] || 'Not set'),
            row('Reported by', person(ticket.requesterId, ticket.requesterName)),
            row('Reported', date(ticket.createdAt)),
            ticket.status === 'NEW' && row('Answer until', date(ticket.responseDeadline)),
            row('Assigned to', ticket.technicianId == null ? 'Nobody yet' : person(ticket.technicianId, ticket.technicianName)),
            ticket.reopenCount > 0 && row('Reopened', ticket.reopenCount + ' of ' + rules.maxReopens + ' times')),
          ticket.resolutionNote && el('div', { class: 'solution' },
            el('h2', {}, ticket.status === 'RESOLVED' || ticket.status === 'CLOSED' ? 'Solution' : 'Last solution'), el('p', { class: 'text' }, ticket.resolutionNote))),
        el('section', { class: 'panel' },
          el('h2', {}, 'History'),
          el('ul', { class: 'history' },
            el('li', {}, 'Reported by ' + person(ticket.requesterId, ticket.requesterName), el('div', { class: 'small' }, date(ticket.createdAt))),
            changes.map(change => el('li', {},
              STATUSES[change.from] + ' → ' + STATUSES[change.to] + ' by ' + person(change.actorId, change.actorName),
              change.note && el('div', { class: 'text' }, change.note),
              el('div', { class: 'small' }, date(change.at))))))))
  ];
}

function waitingText(ticket) {
  if (ticket.status === 'CLOSED') return 'This ticket is closed.';
  if (me.role === 'REQUESTER') {
    if (ticket.status === 'NEW') return 'Your ticket is waiting for a technician.';
    if (ticket.status === 'ASSIGNED') return 'A technician has your ticket but has not started yet.';
    return 'A technician is working on your ticket.';
  }
  return 'Nothing to do for you at the moment.';
}

function technicianSelect(technicians) {
  return el('select', { name: 'technicianId' }, technicians.map(technician =>
    el('option', { value: technician.id, disabled: technician.openTickets >= rules.maxOpenTicketsPerTechnician },
      technician.name + ' (' + technician.openTickets + ' of ' + rules.maxOpenTicketsPerTechnician + ')')));
}

function ticketActions(ticket, technicians) {
  const path = '/api/tickets/' + ticket.id;
  const send = async (method, action, done, body) => {
    try {
      await api(path + action, { method, body });
    } catch (error) {
      if (error.status === 409) await draw();
      throw error;
    }
    await draw();
    show(done);
  };
  const actions = [];
  if (me.role === 'SUPERVISOR' && ticket.status !== 'CLOSED') {
    actions.push(form('Save priority', body => send('PUT', '/priority', 'The priority was saved.', body),
      field('Priority', select('priority', ticket.priority ? PRIORITIES : { '': 'Please choose', ...PRIORITIES },
        ticket.priority || '', { required: true }))));
  }
  if (me.role === 'SUPERVISOR' && ticket.status === 'NEW') {
    const someoneIsFree = technicians.some(technician => technician.openTickets < rules.maxOpenTicketsPerTechnician);
    actions.push(ticket.priority && !someoneIsFree
      ? el('p', { class: 'empty' }, 'Every technician has ' + rules.maxOpenTicketsPerTechnician + ' open tickets. The ticket must wait.')
      : ticket.priority ? form('Assign', body => send('POST', '/assign', 'The ticket was assigned.', { technicianId: Number(body.technicianId) }),
        field('Technician', technicianSelect(technicians)))
      : el('p', { class: 'empty' }, 'Save a priority first. Then you can assign the ticket.'));
  }
  if (me.role === 'SUPERVISOR' && (ticket.status === 'ASSIGNED' || ticket.status === 'IN_PROGRESS')) {
    const others = technicians.filter(technician => technician.id !== ticket.technicianId);
    actions.push(others.some(technician => technician.openTickets < rules.maxOpenTicketsPerTechnician)
      ? form('Give to this technician', body => send('POST', '/reassign', 'The ticket was given to another technician.', { technicianId: Number(body.technicianId), reason: body.reason }),
        field('Another technician', technicianSelect(others)),
        field('Reason', el('input', { name: 'reason', maxlength: 200, required: true }), 'For example: not available, lamp is ordered. The requester cannot read this.'))
      : el('p', { class: 'empty' }, 'No other technician is free, so the ticket cannot be given to someone else.'));
  }
  if (me.role === 'TECHNICIAN' && ticket.technicianId === me.id && ticket.status === 'ASSIGNED') {
    actions.push(form('Start work', () => send('POST', '/start', 'You started to work on this ticket.')));
  }
  if (me.role === 'TECHNICIAN' && ticket.technicianId === me.id && ticket.status === 'IN_PROGRESS') {
    const key = 'solution-' + ticket.id;
    actions.push(keepDraft(key, form('Mark as resolved', async body => {
      await send('POST', '/resolve', 'The ticket was resolved.', body);
      delete drafts.forms[key];
    },
      field('Solution', el('textarea', { name: 'note', maxlength: 1000, required: true }), 'What did you do to fix it?'))));
  }
  if (me.role === 'REQUESTER' && ticket.status === 'RESOLVED') {
    actions.push(form('Yes, it is fixed', () => send('POST', '/close', 'Thank you. The ticket is closed.'),
      el('p', {}, 'Is the problem fixed? Read the solution and check it.')));
    actions.push(ticket.reopenCount < rules.maxReopens
      ? form('No, open it again', () => send('POST', '/reopen', 'The ticket was sent back to the technician.'))
      : el('p', { class: 'empty' }, 'This ticket was already reopened ' + rules.maxReopens + ' times. Please report a new problem.'));
  }
  if (me.role === 'SUPERVISOR' && ticket.status === 'RESOLVED') {
    actions.push(form('Close ticket', () => send('POST', '/close', 'The ticket is closed.')));
  }
  return actions;
}

window.addEventListener('hashchange', () => {
  show('');
  draw();
});

(async () => {
  try {
    me = (await api('/api/me')).data;
    drafts.owner = me.id;
  } catch (error) {
    if (error.status !== 401) show(error.message, true);
  }
  await draw();
})();
