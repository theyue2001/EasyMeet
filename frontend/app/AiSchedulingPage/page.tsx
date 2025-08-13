'use client'
import React, { useState, useEffect } from 'react'
import Intro from '../../components/Intro'
import Header from '../../components/Header'
import AiSpline from '../../components/AiSpline'

export default function AiSchedulingPage() {
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const token = params.get('jwt')

    // if (token) {
    //   localStorage.setItem('jwt', token)
    //   window.history.replaceState({}, document.title, '/')
    // }
  }, [])

  return (
    <>
      <div
        className="fixed inset-0 -z-10 bg-cover bg-center"
        style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <Intro>
          <Header />
          <AiSpline />
        </Intro>
    </>
  )
}
