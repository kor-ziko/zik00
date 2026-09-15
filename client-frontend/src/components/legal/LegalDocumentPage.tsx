import { useEffect, useState } from 'react';
import { getRegistrationTermDocuments } from '../../api/auth';
import { registrationTerms, type RegistrationTerm } from '../../content/registrationTerms';
import SiteFooter from '../layout/SiteFooter';
import SiteHeader from '../layout/SiteHeader';

type LegalDocumentPageProps = {
  documentId: 'termsOfService' | 'privacyPolicy';
};

function LegalDocumentPage({ documentId }: LegalDocumentPageProps) {
  const [document, setDocument] = useState<RegistrationTerm | null>(
    () => registrationTerms.find((term) => term.id === documentId) ?? null,
  );

  useEffect(() => {
    let active = true;
    getRegistrationTermDocuments()
      .then((terms) => {
        const managed = terms.find((term) => term.id === documentId);
        if (active && managed) setDocument(managed);
      })
      .catch(() => undefined);
    return () => { active = false; };
  }, [documentId]);

  return (
    <div className="app-shell information-page-shell">
      <SiteHeader />
      <main className="legal-page header-inner">
        <header className="legal-page-heading">
          <p>{document?.stitle}</p>
          <h1>{document?.title}</h1>
        </header>
        <article className="legal-document">
          {document?.content.split(/\n{2,}/).map((paragraph) => <p key={paragraph}>{paragraph}</p>)}
        </article>
      </main>
      <SiteFooter />
    </div>
  );
}

export default LegalDocumentPage;
