# 附加修复：Animation.getCurrentFrame() ClassCastException 崩溃

**日期：2026-11-29**
**涉及文件：`core/src/main/java/pl/isangeles/senlin/engine/Animation.java`**

## 症状

带 DynamicAvatar 的角色（装备影响外观的动态头像）**在移动中绘制时游戏直接
崩溃退出**：

```
java.lang.ClassCastException: class pl.isangeles.senlin.engine.Image cannot be
cast to class pl.isangeles.senlin.graphic.Sprite
  at pl.isangeles.senlin.graphic.AnimObject.getCurrentSprite(AnimObject.java:305)
  at pl.isangeles.senlin.graphic.DynamicAvatar.draw(DynamicAvatar.java:116)
  at pl.isangeles.senlin.core.character.Character.draw(Character.java:585)
```

实机复现：autopilot 新建游戏进入世界后首个渲染帧即崩溃（run1.log）。

## 根因

Slick2D 的 `Animation` 内部保存调用方传入的 `Image[]` **原实例**；
`getCurrentFrame()` 返回同一实例。而 `AnimObject.getCurrentSprite()` 依赖此
约定把帧强转回 `Sprite`：

```java
// AnimObject.java
public Sprite getCurrentSprite() {
    if (isMove) return (Sprite) move.getCurrentFrame();  // 依赖原实例
    else return idle;
}
```

迁移版 `Animation` 只保存 `TextureRegion[]`，`getCurrentFrame()` 每次
`new Image(region)` 包一个新对象——强转必然失败。

## 修复

`Animation` 增加 `frameImages` 字段保存调用方传入的原实例（`Image[]`），
`getCurrentFrame()/getFrame(index)` 返回原实例（Sprite 子类得以保留）；
内部 region 数组继续用于绘制。对外方法签名与 Slick 完全一致。
