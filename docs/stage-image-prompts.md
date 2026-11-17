# 2D 搭配图片生成记录

使用内置 imagegen。先以用户在本次对话提供的模特全身照生成首套。其余 14 套分别以首套统一人物、站姿和背景，每套另输入对应的两张衣物参考图。最终图片保存在 `app/src/main/assets/stage/`，缩放并编码为 WebP。文件名使用表中 ID，格式为 `上装ID--下装ID.webp`。

## 首套提示词

```text
Use case: identity-preserve. Create one photorealistic full-length 2D fashion try-on photograph for an Android clothing catalog. The user-attached portrait of the adult woman in cream cardigan and taupe polka-dot midi skirt is the visual reference. Closely preserve her facial appearance, long softly waved dark hair, right-side silver clip (viewer right), understated earrings, natural makeup, straight-on relaxed stance, relaxed arms beside her hips, and ivory pointed pumps. Replace her outfit with an oatmeal-beige draped asymmetric boat-neck knit top with one shoulder subtly revealed and a glimpse of light inner trim, long fitted cuffs, and a slim dark-brown belt at the waist. Pair it with ivory high-waisted floor-length wide-leg trousers with a front button and discreet pressed folds. Reference photo styling, realistic retail fabrics, no polka dots, no cardigan. Front head-to-toe vertical photograph, looking at camera. Straight camera and symmetrical framing, white seamless background with very faint contact shadow, clothing stays readable against white, figure centered, from hair near 5% of frame height to shoes near 96%, both shoes entirely visible. No black bars, text, props, watermark, collage, dividers or additional people.
```

## 其余组合的提示词

```text
Use case: identity-preserve. One full-length vertical 2D fashion catalog photograph. Image 1 is the pose, identity, proportions, and background reference. Preserve the same adult woman’s face, relaxed arms at her sides, side-swept long softly wavy black hair and silver clip, subtle jewelry, ivory pumps, camera height, centered alignment, head and feet positions, soft lighting, and near-white seamless background. Change wardrobe only. Image 2 is the top reference: {top}. Image 3 is the bottom reference: {bottom}. Match each item’s colors, silhouettes, and distinctive construction closely. Keep hemlines natural and both items visible at the waist. The only clothes she wears are the requested two garments and the same shoes. Head-to-toe in one photo, with shoes and hair completely in frame. Keep very similar spacing and scale to Image 1 (hair near the top edge, toes near the bottom). No text, black bars, panels, collage, watermarks, props or additional people.
```

| 物品 ID | 参考文件（`reference/clothes/`） | 提示词中的物品描述 |
| --- | --- | --- |
| `sample-oatmeal-top` | `oatmeal-asymmetric-top.jpg` | oatmeal taupe knit, wide tilted one-shoulder neckline with light inner trim, fitted long ruched wrist-length sleeves, thin dark brown belt over the dropped hem |
| `sample-yellow-cardigan` | `yellow-tie-cardigan.jpg` | soft pale pastel butter-yellow fitted long-sleeved button-front knit cardigan, white pointed collar with thin grey-blue line details, slim grey-blue striped necktie with tiny clips, cardigan ending around waist |
| `sample-black-collar-top` | `black-striped-collar-top.jpg` | fitted black top with a prominent charcoal grey fine pinstripe pointed shirt collar and pinstripe shirt front inset in a deep V, matching turned-up pinstripe elbow-length cuffs, clean curved fitted black hem |
| `sample-ivory-trousers` | `ivory-wide-leg-trousers.jpg` | warm ivory tailored high-waisted solid wide-leg trousers with button, vertical front creases and floor-skimming hems |
| `sample-lace-jeans` | `light-blue-lace-jeans.jpg` | pale icy blue relaxed full-length wide-leg denim with a white lace wrap ribbon tied at the front-right hip and long hanging white ribbon ends |
| `sample-brown-asymmetric-skirt` | `brown-asymmetric-skirt.jpg` | medium warm tobacco-brown corduroy knee-length flared A-line skirt with pockets and a curved-to-pointed asymmetric hem lower at sides; offset visible small dark buttons down the center-right, high-rise structured waistband |
| `sample-plaid-ruffle-skirt` | `brown-plaid-ruffle-skirt.jpg` | dark chocolate brown tight small-scale plaid high-waisted above-knee skirt with three tiered ruffles, dark bow at front-left hip, and grey-white scalloped lace peeking out from under the hem |
| `sample-charcoal-pleated-skirt` | `charcoal-pleated-skirt.jpg` | solid charcoal-grey high-waisted ankle-length skirt with deep vertical knife pleats and a narrow black belt with small silver buckle; wide swooping hem, softer tailored fabric |
