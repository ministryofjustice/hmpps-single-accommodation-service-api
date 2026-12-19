//= require govuk_tech_docs

var mermaidScript = document.createElement('script');
mermaidScript.src = 'https://cdn.jsdelivr.net/npm/mermaid@11.12.2/dist/mermaid.min.js';
mermaidScript.onload = function () {
  window.mermaid.initialize({ startOnLoad: false });
  window.mermaid.run({ querySelector: '.mermaid' }).catch(function (error) {
    console.error('Failed to render Mermaid diagrams:', error);
  });
};
mermaidScript.onerror = function () {
  console.error('Failed to load Mermaid from the CDN');
};
document.head.appendChild(mermaidScript);
