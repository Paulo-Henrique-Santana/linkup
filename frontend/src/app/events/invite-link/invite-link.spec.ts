import { ComponentFixture, TestBed } from '@angular/core/testing';
import { InviteLink } from './invite-link';

describe('InviteLink', () => {
  const link = `${location.origin}/events/3f0c`;

  let fixture: ComponentFixture<InviteLink>;
  let writeText: ReturnType<typeof vi.fn>;

  const element = () => fixture.nativeElement as HTMLElement;
  const field = () => element().querySelector('input')!;
  const button = () => element().querySelector('button')!;
  const status = () => element().querySelector('[role=status]')?.textContent;
  const settle = () => vi.advanceTimersByTimeAsync(20);

  const copy = async () => {
    button().click();
    await settle();
  };

  beforeEach(async () => {
    vi.useFakeTimers();
    writeText = vi.fn().mockResolvedValue(undefined);
    vi.stubGlobal('navigator', { ...navigator, clipboard: { writeText } });
    fixture = TestBed.createComponent(InviteLink);
    fixture.componentRef.setInput('inviteCode', '3f0c');
    document.body.append(element());
    await settle();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.useRealTimers();
  });

  it('should show the link in a read-only field', () => {
    expect(field().value).toBe(link);
    expect(field().readOnly).toBe(true);
    expect(element().querySelector('label[for=invite-link]')?.textContent).toBe(
      'Mande este link para seus amigos',
    );
  });

  it('should copy the link and tell it for a moment', async () => {
    expect(button().textContent?.trim()).toBe('Copiar');

    await copy();
    expect(writeText).toHaveBeenCalledExactlyOnceWith(link);
    expect(button().textContent?.trim()).toBe('Copiado');
    expect(status()).toBe('Link copiado');

    await vi.advanceTimersByTimeAsync(2_000);
    await settle();
    expect(button().textContent?.trim()).toBe('Copiar');
    expect(status()).toBe('');
  });

  it('should select the link when it cannot be copied', async () => {
    writeText.mockRejectedValueOnce(new DOMException('denied', 'NotAllowedError'));

    await copy();
    expect(button().textContent?.trim()).toBe('Copiar');
    expect(element().querySelector('p-message')?.textContent?.trim()).toBe(
      'Não foi possível copiar. O link está selecionado: copie manualmente.',
    );
    expect(document.activeElement).toBe(field());
    expect([field().selectionStart, field().selectionEnd]).toEqual([0, link.length]);

    await copy();
    expect(element().querySelector('p-message')).toBeNull();
    expect(button().textContent?.trim()).toBe('Copiado');
  });

  it('should select the link where the browser does not allow copying', async () => {
    vi.stubGlobal('navigator', {});

    await copy();
    expect(element().querySelector('p-message')).not.toBeNull();
    expect(document.activeElement).toBe(field());
  });
});
