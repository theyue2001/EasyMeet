import React from 'react';
import Spline from '@splinetool/react-spline';

const AiSpline = () => {
  return (
    // A. 不扣導覽列：全滿螢幕
    // <section className="relative w-full h-[100svh] overflow-hidden">

    // B. 扣導覽列（把 64px/80px 換成你的 header 高度）
    <section className="relative w-full overflow-hidden h-[calc(100svh-64px)] md:h-[calc(100vh-80px)]">
      <Spline
        scene="https://prod.spline.design/wwcICll28aB1L3Q1/scene.splinecode"
        className="block w-full h-full"
        style={{ background: 'transparent' }}
      />
    </section>
  );
};

export default AiSpline;
