import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";

/**
 * Compact Markdown rendering for widget-sized text.
 *
 * Styles are declared per element rather than through a typography plugin,
 * whose article-scale spacing dwarfs a few lines in a dashboard tile. Raw HTML
 * is not enabled, so entries can only ever produce these elements.
 */
export function Markdown({ children }: { children: string }) {
  return (
    <div className="text-sm leading-relaxed break-words">
      <ReactMarkdown
        remarkPlugins={[remarkGfm]}
        components={{
          p: ({ children }) => <p className="mb-2 last:mb-0">{children}</p>,
          h1: ({ children }) => (
            <h1 className="mb-1 text-base font-semibold">{children}</h1>
          ),
          h2: ({ children }) => (
            <h2 className="mb-1 text-sm font-semibold">{children}</h2>
          ),
          h3: ({ children }) => (
            <h3 className="mb-1 text-sm font-medium">{children}</h3>
          ),
          ul: ({ children }) => (
            <ul className="mb-2 ml-4 list-disc last:mb-0 [&_ul]:mb-0">{children}</ul>
          ),
          ol: ({ children }) => (
            <ol className="mb-2 ml-4 list-decimal last:mb-0">{children}</ol>
          ),
          li: ({ children }) => <li className="mb-0.5">{children}</li>,
          a: ({ href, children }) => (
            <a
              href={href}
              target="_blank"
              rel="noreferrer noopener"
              className="text-primary underline underline-offset-2"
            >
              {children}
            </a>
          ),
          code: ({ children, className }) =>
            // Fenced blocks arrive with a language class and are wrapped in <pre>;
            // bare inline code has none, and gets a subtler treatment.
            className ? (
              <code className={className}>{children}</code>
            ) : (
              <code className="rounded bg-muted px-1 py-0.5 font-mono text-xs">
                {children}
              </code>
            ),
          pre: ({ children }) => (
            <pre className="mb-2 overflow-x-auto rounded-md bg-muted p-2 font-mono text-xs last:mb-0">
              {children}
            </pre>
          ),
          blockquote: ({ children }) => (
            <blockquote className="mb-2 border-l-2 pl-2 text-muted-foreground last:mb-0">
              {children}
            </blockquote>
          ),
          hr: () => <hr className="my-2" />,
          table: ({ children }) => (
            <div className="mb-2 overflow-x-auto last:mb-0">
              <table className="w-full text-xs">{children}</table>
            </div>
          ),
          th: ({ children }) => (
            <th className="border-b py-1 pr-2 text-left font-medium">{children}</th>
          ),
          td: ({ children }) => <td className="py-1 pr-2">{children}</td>,
          input: (props) => (
            // GFM task list checkboxes; read-only, since the source is the text.
            <input {...props} className="mr-1 align-middle accent-primary" />
          ),
        }}
      >
        {children}
      </ReactMarkdown>
    </div>
  );
}
