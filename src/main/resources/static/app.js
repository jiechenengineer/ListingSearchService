(() => {
  const form = document.getElementById('searchForm');
  const status = document.getElementById('status');
  const resultsBody = document.getElementById('resultsBody');
  const pageInfo = document.getElementById('pageInfo');
  const pageNumber = document.getElementById('pageNumber');
  const previousButton = document.getElementById('previousButton');
  const nextButton = document.getElementById('nextButton');

  let currentPage = 0;
  let currentPageSize = 5;
  let lastPage = null;

  function valueOf(name) {
    return String(new FormData(form).get(name) ?? '').trim();
  }

  function setStatus(message, isError = false) {
    status.textContent = message;
    status.className = isError ? 'error' : '';
  }

  function addCell(row, text, className = '') {
    const cell = document.createElement('td');
    cell.textContent = text;
    if (className) cell.className = className;
    row.appendChild(cell);
    return cell;
  }

  function renderResults(data) {
    resultsBody.replaceChildren();
    if (!data.results.length) {
      const row = document.createElement('tr');
      const cell = document.createElement('td');
      cell.colSpan = 6;
      cell.className = 'empty';
      cell.textContent = 'No listings match these filters. Try widening your search.';
      row.appendChild(cell);
      resultsBody.appendChild(row);
    } else {
      for (const item of data.results) {
        const listing = item.listing;
        const row = document.createElement('tr');

        const propertyCell = document.createElement('td');
        const address = document.createElement('strong');
        address.textContent = listing.address;
        const location = document.createElement('span');
        location.className = 'muted';
        location.textContent = `${listing.city}, ${listing.state} ${listing.zip} · ${listing.source} · ${listing.status}`;
        propertyCell.append(address, location);
        row.appendChild(propertyCell);

        addCell(row, new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(listing.price));
        addCell(row, `${listing.bedrooms} bd / ${listing.bathrooms} ba`);
        addCell(row, listing.sqft.toLocaleString('en-US'));
        addCell(row, listing.listedDate);

        const scoreCell = document.createElement('td');
        const score = document.createElement('span');
        score.className = 'score';
        score.textContent = `${item.relevanceScore.toFixed(2)}`;
        score.title = item.budgetFitScore == null
          ? `Recency score: ${item.recencyScore}`
          : `Budget fit: ${item.budgetFitScore}; recency: ${item.recencyScore}`;
        scoreCell.appendChild(score);
        row.appendChild(scoreCell);
        resultsBody.appendChild(row);
      }
    }

    const first = data.totalElements === 0 ? 0 : data.page * data.pageSize + 1;
    const last = data.page * data.pageSize + data.results.length;
    pageInfo.textContent = `${data.totalElements} listing${data.totalElements === 1 ? '' : 's'} · showing ${first}–${last}`;
    pageNumber.textContent = data.totalPages === 0
      ? 'Page 0 of 0'
      : `Page ${data.page + 1} of ${data.totalPages}`;
    previousButton.disabled = !data.hasPrevious;
    nextButton.disabled = !data.hasNext;
    lastPage = data;
  }

  async function search(page = 0) {
    currentPage = page;
    const params = new URLSearchParams();
    for (const name of ['minPrice', 'maxPrice', 'minBedrooms', 'city', 'keyword', 'targetBudget']) {
      const value = valueOf(name);
      if (value !== '') params.set(name, value);
    }
    const pageSizeValue = valueOf('pageSize');
    params.set('page', String(currentPage));
    params.set('pageSize', pageSizeValue || String(currentPageSize));

    setStatus('Searching listings…');
    resultsBody.replaceChildren();
    const loadingRow = document.createElement('tr');
    const loadingCell = document.createElement('td');
    loadingCell.colSpan = 6;
    loadingCell.className = 'empty';
    loadingCell.textContent = 'Loading results…';
    loadingRow.appendChild(loadingCell);
    resultsBody.appendChild(loadingRow);
    previousButton.disabled = true;
    nextButton.disabled = true;

    try {
      const response = await fetch(`/api/listings/search?${params.toString()}`, {
        headers: { 'Accept': 'application/json' }
      });
      const data = await response.json();
      if (!response.ok) {
        throw new Error(data.message || `Request failed with HTTP ${response.status}`);
      }
      currentPageSize = data.pageSize;
      renderResults(data);
      setStatus(data.totalElements === 0 ? 'No results found.' : 'Search complete. Results are sorted by relevance.');
    } catch (error) {
      resultsBody.replaceChildren();
      const row = document.createElement('tr');
      const cell = document.createElement('td');
      cell.colSpan = 6;
      cell.className = 'empty';
      cell.textContent = 'Results could not be loaded.';
      row.appendChild(cell);
      resultsBody.appendChild(row);
      pageInfo.textContent = 'Search failed';
      pageNumber.textContent = `Page ${currentPage + 1}`;
      setStatus(error.message || 'Unable to contact the listing service.', true);
      lastPage = null;
    }
  }

  form.addEventListener('submit', event => {
    event.preventDefault();
    search(0);
  });

  form.addEventListener('reset', () => {
    // Let the browser reset the controls before reading their values.
    window.setTimeout(() => {
      currentPageSize = 5;
      search(0);
    }, 0);
  });

  previousButton.addEventListener('click', () => {
    if (lastPage && lastPage.hasPrevious) search(currentPage - 1);
  });

  nextButton.addEventListener('click', () => {
    if (lastPage && lastPage.hasNext) search(currentPage + 1);
  });

  search(0);
})();
