require 'govuk_tech_docs'
require 'cgi'

GovukTechDocs.configure(self)

activate :relative_assets
set :relative_links, true

class MermaidHTMLRenderer < GovukTechDocs::TechDocsHTMLRenderer
  def block_code(text, lang)
    return super unless lang == 'mermaid'

    %(<pre class="mermaid" tabindex="0">#{CGI.escapeHTML(text)}</pre>)
  end
end

set :markdown, config[:markdown].merge(
  renderer: MermaidHTMLRenderer.new(with_toc_data: true, api: true, context: self)
)

class ProjectSourceUrls < GovukTechDocs::SourceUrls
  private

  def source_from_file
    path = current_page.file_descriptor[:relative_path].to_s
    if path == 'search/index.html.erb' && !File.file?(File.join('source', path))
      "https://github.com/alphagov/tech-docs-gem/blob/v#{GovukTechDocs::VERSION}/lib/source/#{path}"
    else
      "#{repo_url}/blob/#{repo_branch}/tech-docs/source/#{path}"
    end
  end
end

helpers do
  def source_urls
    ProjectSourceUrls.new(current_page, config)
  end

  def github_file_url(path)
    "#{source_urls.repo_url}/blob/#{source_urls.repo_branch}/#{path}"
  end
end
