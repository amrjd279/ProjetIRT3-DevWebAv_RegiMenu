import assert from 'node:assert/strict';
import test from 'node:test';
import { parseInstructions } from './recipeInstructions.js';

test('splits compact recipe instructions into readable steps', () => {
  const instructions = '1. Rinse the kidney beans and brown rice separately. Cover the kidney beans with water and soak for 8 hours or overnight. In a separate bowl, cover the brown rice with water and soak for 8 hours or overnight.Drain and rinse the kidney beans, then transfer to a medium saucepan and cover with fresh water. Bring to a boil, reduce heat to medium-low, cover, and simmer for 1 hour or until just tender but not falling apart. Drain and set aside.Heat the oil in a large saucepan over medium heat. When hot, add the onion and saut for 5 minutes. Now add the garlic, carrots, celery and green beans, and stir for another 5 minutes. Next add the tomatoes, red pepper, eggplant, sage, thyme, marjoram and celery seed, and continue to stir for another few minutes.Pour in the vegetable stock, liquid smoke, rice and the cooked kidney beans. Bring to a boil, reduce heat to medium low, cover, and cook, stirring occasionally, for 45 minutes or until the rice is tender. Add water as necessary if the stew becomes too dry.Season with sriracha, salt and pepper, and taste for seasoning add more liquid smoke, sriracha, salt, pepper or herbs as desired.';

  const steps = parseInstructions(instructions);

  assert.ok(steps.length >= 12);
  assert.equal(steps[0], 'Rinse the kidney beans and brown rice separately.');
  assert.ok(steps.includes('Drain and rinse the kidney beans, then transfer to a medium saucepan and cover with fresh water.'));
  assert.ok(steps.includes('Pour in the vegetable stock, liquid smoke, rice and the cooked kidney beans.'));
  assert.ok(steps.at(-1).includes('taste for seasoning add more liquid smoke'));
});

test('keeps newline-delimited structured steps separate', () => {
  assert.deepEqual(
    parseInstructions('Rinse the beans.\nSimmer until tender.'),
    ['Rinse the beans.', 'Simmer until tender.'],
  );
});
