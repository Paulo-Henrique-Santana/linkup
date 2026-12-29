import { TestBed } from '@angular/core/testing';
import { UserAvatar } from './user-avatar';

describe('UserAvatar', () => {
  it('should show the icon until the URL changes when the image does not load', async () => {
    const fixture = TestBed.createComponent(UserAvatar);
    const element = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('avatarUrl', 'https://avatar/old.png');
    await fixture.whenStable();
    expect(element.querySelector('.pi-user')).toBeNull();

    element.querySelector('img')!.dispatchEvent(new Event('error'));
    await fixture.whenStable();
    expect(element.querySelector('img')).toBeNull();
    expect(element.querySelector('.pi-user')).not.toBeNull();

    fixture.componentRef.setInput('avatarUrl', 'https://avatar/new.png');
    await fixture.whenStable();
    expect(element.querySelector('img')?.getAttribute('src')).toBe('https://avatar/new.png');
  });
});
